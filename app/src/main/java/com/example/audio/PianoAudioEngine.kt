package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import com.example.model.SoundPatch
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh

data class AudioTelemetry(
    val waveform: FloatArray = FloatArray(64),
    val spectrum: FloatArray = FloatArray(24),
    val rmsLevel: Float = 0f,
    val activeVoiceCount: Int = 0
)

class PianoAudioEngine {

    companion object {
        private const val SAMPLE_RATE = 44100
        private const val BUFFER_FRAMES = 512
        private const val MAX_VOICES = 16
        private const val TWO_PI = 2.0 * PI
    }

    private sealed interface AudioCommand {
        data class NoteOn(val midi: Int, val velocity: Float) : AudioCommand
        data class NoteOff(val midi: Int) : AudioCommand
        data class SetSustain(val enabled: Boolean) : AudioCommand
        data class SetPatch(val patch: SoundPatch) : AudioCommand
        data class SetWarmth(val warmth: Float) : AudioCommand
        data class MetronomeClick(val accent: Boolean) : AudioCommand
        data object Panic : AudioCommand
    }

    private class Voice(
        val midi: Int,
        val freq: Double,
        val velocity: Float,
        val patch: SoundPatch
    ) {
        var phase1 = 0.0
        var phase2 = 0.0
        var phase3 = 0.0
        var phase4 = 0.0
        var ageSeconds = 0.0f
        var envLevel = 0.0f
        var keyHeld = true
        var sustained = false
        var active = true

        fun nextSample(dt: Float, warmth: Float): Float {
            if (!active) return 0f
            ageSeconds += dt

            // Envelope
            val attack = patch.attackSeconds.coerceAtLeast(0.002f)
            if (ageSeconds < attack) {
                envLevel = (ageSeconds / attack).coerceIn(0f, 1f)
            } else if (keyHeld || sustained) {
                val decayFactor = exp(-patch.decayRate * dt)
                envLevel *= decayFactor
            } else {
                val releaseFactor = exp(-patch.releaseRate * dt)
                envLevel *= releaseFactor
            }

            if (envLevel < 0.0005f && ageSeconds > attack) {
                active = false
                return 0f
            }

            val brightness = (0.35f + warmth * 0.65f)
            val dPhase1 = TWO_PI * freq * dt

            val raw = when (patch) {
                SoundPatch.CONCERT_GRAND -> {
                    phase1 += dPhase1
                    phase2 += dPhase1 * 2.0
                    phase3 += dPhase1 * 3.001
                    phase4 += dPhase1 * 4.003
                    if (phase1 > TWO_PI) phase1 -= TWO_PI
                    if (phase2 > TWO_PI) phase2 -= TWO_PI
                    if (phase3 > TWO_PI) phase3 -= TWO_PI
                    if (phase4 > TWO_PI) phase4 -= TWO_PI

                    val hammerDecay = exp(-ageSeconds * 14f)
                    val h1 = sin(phase1)
                    val h2 = sin(phase2) * (0.36 * brightness)
                    val h3 = sin(phase3) * (0.18 * brightness * exp(-ageSeconds * 2.2f))
                    val h4 = sin(phase4) * (0.10 * brightness * hammerDecay)
                    (h1 + h2 + h3 + h4).toFloat() * 0.62f
                }

                SoundPatch.RHODES_MK1 -> {
                    phase1 += dPhase1
                    phase2 += dPhase1 * 4.0 // bell tine overtone
                    phase3 += TWO_PI * 4.2 * dt // subtle stereo-like tremolo
                    if (phase1 > TWO_PI) phase1 -= TWO_PI
                    if (phase2 > TWO_PI) phase2 -= TWO_PI
                    if (phase3 > TWO_PI) phase3 -= TWO_PI

                    val tineBurst = exp(-ageSeconds * 10f) * 0.45f * brightness
                    val tremolo = 0.88f + 0.12f * sin(phase3).toFloat()
                    val fm = sin(phase1 + tineBurst * sin(phase2))
                    val warmSub = sin(phase1 * 0.5) * 0.14
                    ((fm + warmSub).toFloat() * tremolo) * 0.68f
                }

                SoundPatch.ANALOG_WARMTH -> {
                    phase1 += dPhase1 * 0.996
                    phase2 += dPhase1 * 1.004
                    phase3 += dPhase1 * 2.0
                    if (phase1 > TWO_PI) phase1 -= TWO_PI
                    if (phase2 > TWO_PI) phase2 -= TWO_PI
                    if (phase3 > TWO_PI) phase3 -= TWO_PI

                    val body = sin(phase1) + sin(phase2)
                    val fifth = sin(phase3) * (0.28 * brightness)
                    val warmthPad = sin(phase1 * 2.0) * 0.18 * brightness
                    ((body * 0.5 + fifth + warmthPad).toFloat()) * 0.58f
                }

                SoundPatch.CRYSTAL_CELESTA -> {
                    phase1 += dPhase1
                    phase2 += dPhase1 * 2.756 // glassy harmonic
                    phase3 += dPhase1 * 5.404
                    if (phase1 > TWO_PI) phase1 -= TWO_PI
                    if (phase2 > TWO_PI) phase2 -= TWO_PI
                    if (phase3 > TWO_PI) phase3 -= TWO_PI

                    val shimmer1 = exp(-ageSeconds * 3.5f) * 0.35f * brightness
                    val shimmer2 = exp(-ageSeconds * 7.5f) * 0.18f * brightness
                    val wave = sin(phase1) + sin(phase2) * shimmer1 + sin(phase3) * shimmer2
                    wave.toFloat() * 0.60f
                }
            }

            return raw * envLevel * velocity
        }
    }

    private class ClickBurst(val accent: Boolean) {
        var age = 0f
        var phase = 0.0
        val freq = if (accent) 1320.0 else 880.0
        var active = true

        fun nextSample(dt: Float): Float {
            if (!active) return 0f
            age += dt
            if (age > 0.045f) {
                active = false
                return 0f
            }
            phase += TWO_PI * freq * dt
            val env = exp(-age * 95f)
            return (sin(phase).toFloat() * env) * (if (accent) 0.32f else 0.20f)
        }
    }

    private val commands = ConcurrentLinkedQueue<AudioCommand>()
    private val running = AtomicBoolean(false)
    private val telemetryRef = AtomicReference(AudioTelemetry())
    private var audioThread: Thread? = null

    val telemetry: AudioTelemetry
        get() = telemetryRef.get()

    fun start() {
        if (running.getAndSet(true)) return
        audioThread = Thread({
            try {
                Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
            } catch (_: Throwable) {
            }
            runAudioLoop()
        }, "KlaviaAudioEngine").apply {
            isDaemon = true
            start()
        }
    }

    fun noteOn(midi: Int, velocity: Float = 0.85f) {
        commands.offer(AudioCommand.NoteOn(midi, velocity.coerceIn(0.1f, 1f)))
    }

    fun noteOff(midi: Int) {
        commands.offer(AudioCommand.NoteOff(midi))
    }

    fun setSustain(enabled: Boolean) {
        commands.offer(AudioCommand.SetSustain(enabled))
    }

    fun setPatch(patch: SoundPatch) {
        commands.offer(AudioCommand.SetPatch(patch))
    }

    fun setWarmth(warmth: Float) {
        commands.offer(AudioCommand.SetWarmth(warmth.coerceIn(0.15f, 1f)))
    }

    fun triggerMetronome(accent: Boolean) {
        commands.offer(AudioCommand.MetronomeClick(accent))
    }

    fun panicAllNotesOff() {
        commands.offer(AudioCommand.Panic)
    }

    fun release() {
        running.set(false)
        audioThread?.interrupt()
        audioThread = null
    }

    private fun runAudioLoop() {
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(BUFFER_FRAMES * 2)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Throwable) {
            null
        }

        if (track == null || track.state != AudioTrack.STATE_INITIALIZED) {
            runSilentTelemetryLoop()
            return
        }

        try {
            track.play()
        } catch (_: Throwable) {
            runSilentTelemetryLoop()
            return
        }

        val pcmBuffer = ShortArray(BUFFER_FRAMES)
        val floatBuffer = FloatArray(BUFFER_FRAMES)
        val voices = ArrayList<Voice>(MAX_VOICES)
        val clicks = ArrayList<ClickBurst>(4)
        var currentPatch = SoundPatch.CONCERT_GRAND
        var sustainEnabled = true
        var warmth = 0.72f
        val dt = 1f / SAMPLE_RATE
        val smoothedSpectrum = FloatArray(24)

        try {
            while (running.get()) {
                drainCommands(
                    voices = voices,
                    clicks = clicks,
                    onPatch = { currentPatch = it },
                    onSustain = { enabled ->
                        sustainEnabled = enabled
                        if (!enabled) {
                            voices.forEach { v -> if (!v.keyHeld) v.sustained = false }
                        }
                    },
                    onWarmth = { warmth = it },
                    getPatch = { currentPatch },
                    getSustain = { sustainEnabled }
                )

                var sumSq = 0f
                for (i in 0 until BUFFER_FRAMES) {
                    var mix = 0f
                    var vIdx = voices.size - 1
                    while (vIdx >= 0) {
                        val v = voices[vIdx]
                        mix += v.nextSample(dt, warmth)
                        if (!v.active) {
                            voices.removeAt(vIdx)
                        }
                        vIdx--
                    }
                    var cIdx = clicks.size - 1
                    while (cIdx >= 0) {
                        val c = clicks[cIdx]
                        mix += c.nextSample(dt)
                        if (!c.active) {
                            clicks.removeAt(cIdx)
                        }
                        cIdx--
                    }

                    // Soft limiting to prevent clipping during dense chords
                    val limited = tanh((mix * 0.58).toDouble()).toFloat()
                    floatBuffer[i] = limited
                    sumSq += limited * limited
                    pcmBuffer[i] = (limited * 32767f).toInt().coerceIn(-32768, 32767).toShort()
                }

                updateTelemetry(floatBuffer, voices, smoothedSpectrum, sumSq)
                track.write(pcmBuffer, 0, BUFFER_FRAMES)
            }
        } catch (_: Throwable) {
        } finally {
            runCatching {
                track.stop()
                track.release()
            }
        }
    }

    private fun runSilentTelemetryLoop() {
        val voices = ArrayList<Voice>(MAX_VOICES)
        val clicks = ArrayList<ClickBurst>(4)
        val floatBuffer = FloatArray(BUFFER_FRAMES)
        var currentPatch = SoundPatch.CONCERT_GRAND
        var sustainEnabled = true
        var warmth = 0.72f
        val dt = 1f / SAMPLE_RATE
        val smoothedSpectrum = FloatArray(24)

        while (running.get()) {
            drainCommands(
                voices = voices,
                clicks = clicks,
                onPatch = { currentPatch = it },
                onSustain = { sustainEnabled = it },
                onWarmth = { warmth = it },
                getPatch = { currentPatch },
                getSustain = { sustainEnabled }
            )
            var sumSq = 0f
            for (i in 0 until BUFFER_FRAMES) {
                var mix = 0f
                for (vIdx in voices.indices.reversed()) {
                    val v = voices[vIdx]
                    mix += v.nextSample(dt, warmth)
                    if (!v.active) voices.removeAt(vIdx)
                }
                val limited = tanh((mix * 0.58).toDouble()).toFloat()
                floatBuffer[i] = limited
                sumSq += limited * limited
            }
            updateTelemetry(floatBuffer, voices, smoothedSpectrum, sumSq)
            try {
                Thread.sleep(11)
            } catch (_: InterruptedException) {
                break
            }
        }
    }

    private inline fun drainCommands(
        voices: ArrayList<Voice>,
        clicks: ArrayList<ClickBurst>,
        onPatch: (SoundPatch) -> Unit,
        onSustain: (Boolean) -> Unit,
        onWarmth: (Float) -> Unit,
        getPatch: () -> SoundPatch,
        getSustain: () -> Boolean
    ) {
        while (true) {
            val cmd = commands.poll() ?: break
            when (cmd) {
                is AudioCommand.NoteOn -> {
                    voices.removeAll { it.midi == cmd.midi }
                    if (voices.size >= MAX_VOICES) {
                        voices.removeAt(0)
                    }
                    voices.add(
                        Voice(
                            midi = cmd.midi,
                            freq = MusicTheory.midiToFreq(cmd.midi),
                            velocity = cmd.velocity,
                            patch = getPatch()
                        )
                    )
                }
                is AudioCommand.NoteOff -> {
                    val sustain = getSustain()
                    voices.forEach { v ->
                        if (v.midi == cmd.midi) {
                            v.keyHeld = false
                            v.sustained = sustain
                        }
                    }
                }
                is AudioCommand.SetSustain -> onSustain(cmd.enabled)
                is AudioCommand.SetPatch -> onPatch(cmd.patch)
                is AudioCommand.SetWarmth -> onWarmth(cmd.warmth)
                is AudioCommand.MetronomeClick -> {
                    if (clicks.size >= 4) clicks.removeAt(0)
                    clicks.add(ClickBurst(cmd.accent))
                }
                AudioCommand.Panic -> {
                    voices.clear()
                    clicks.clear()
                }
            }
        }
    }

    private fun updateTelemetry(
        floatBuffer: FloatArray,
        voices: List<Voice>,
        smoothedSpectrum: FloatArray,
        sumSq: Float
    ) {
        val wave = FloatArray(64)
        val step = BUFFER_FRAMES / 64
        for (i in 0 until 64) {
            wave[i] = floatBuffer[i * step]
        }

        // Map active voice pitches + harmonic energy into 24 crisp spectrum bands
        val targetSpectrum = FloatArray(24)
        for (v in voices) {
            val normMidi = ((v.midi - 36).coerceIn(0, 48)) / 48f
            val centerBin = (normMidi * 20f).toInt().coerceIn(0, 23)
            val energy = (v.envLevel * v.velocity).coerceIn(0f, 1f)
            targetSpectrum[centerBin] = (targetSpectrum[centerBin] + energy).coerceAtMost(1f)
            if (centerBin + 1 < 24) {
                targetSpectrum[centerBin + 1] = (targetSpectrum[centerBin + 1] + energy * 0.52f).coerceAtMost(1f)
            }
            if (centerBin - 1 >= 0) {
                targetSpectrum[centerBin - 1] = (targetSpectrum[centerBin - 1] + energy * 0.45f).coerceAtMost(1f)
            }
            // 2nd harmonic energy
            val harmBin = (centerBin + 5).coerceAtMost(23)
            targetSpectrum[harmBin] = (targetSpectrum[harmBin] + energy * 0.36f).coerceAtMost(1f)
        }

        for (b in 0 until 24) {
            val target = targetSpectrum[b]
            smoothedSpectrum[b] = if (target > smoothedSpectrum[b]) {
                smoothedSpectrum[b] * 0.45f + target * 0.55f
            } else {
                smoothedSpectrum[b] * 0.86f + target * 0.14f
            }
        }

        val rms = kotlin.math.sqrt(sumSq / BUFFER_FRAMES).coerceIn(0f, 1f)
        telemetryRef.set(
            AudioTelemetry(
                waveform = wave,
                spectrum = smoothedSpectrum.copyOf(),
                rmsLevel = rms,
                activeVoiceCount = voices.size
            )
        )
    }
}
