package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioTelemetry
import com.example.audio.MusicTheory
import com.example.audio.PianoAudioEngine
import com.example.data.RepertoireLibrary
import com.example.data.StudioPreferencesRepository
import com.example.data.StudioSettings
import com.example.model.PlayMode
import com.example.model.RecordedNoteEvent
import com.example.model.RepertoirePiece
import com.example.model.RisingTrailNote
import com.example.model.ScaleType
import com.example.model.SoundPatch
import com.example.model.VisualEngineMode
import com.example.model.VoicingMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class StudioUiState(
    val settings: StudioSettings = StudioSettings(),
    val activeMidis: Set<Int> = emptySet(),
    val hintMidis: Set<Int> = emptySet(),
    val risingTrails: List<RisingTrailNote> = emptyList(),
    val detectedChordLabel: String = "Ready",
    val playMode: PlayMode = PlayMode.FREE_PLAY,
    val currentPiece: RepertoirePiece? = RepertoireLibrary.pieces.first(),
    val isPlayingSequence: Boolean = false,
    val currentBeat: Float = 0f,
    val guidedScore: Int = 0,
    val guidedStreak: Int = 0,
    val isRecording: Boolean = false,
    val recordedTake: List<RecordedNoteEvent> = emptyList(),
    val metronomeActive: Boolean = false,
    val metronomeBeatIndex: Int = 0,
    val showRepertoireSheet: Boolean = false,
    val showSoundRackSheet: Boolean = false
)

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = StudioPreferencesRepository(application.applicationContext)
    private val audioEngine = PianoAudioEngine()

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    private val userPressedVoices = mutableMapOf<Int, List<Int>>()
    private val activeTrailIds = mutableMapOf<Int, Long>()
    private var nextTrailId = 1L

    private var recordStartMs = 0L
    private val inProgressRecordNotes = mutableMapOf<Int, Pair<Long, Float>>()
    private val recordedEventsBuffer = mutableListOf<RecordedNoteEvent>()

    private var playbackJob: Job? = null
    private var metronomeJob: Job? = null
    private var trailPruneJob: Job? = null

    init {
        audioEngine.start()
        viewModelScope.launch {
            prefsRepo.settingsFlow.collect { loaded ->
                audioEngine.setPatch(loaded.soundPatch)
                audioEngine.setSustain(loaded.sustainOn)
                audioEngine.setWarmth(loaded.warmthFilter)
                _uiState.update { it.copy(settings = loaded) }
            }
        }
        trailPruneJob = viewModelScope.launch {
            while (isActive) {
                delay(400)
                val now = System.nanoTime()
                _uiState.update { state ->
                    val pruned = state.risingTrails.filter { trail ->
                        trail.endTimeNs == null || (now - trail.endTimeNs) < 2_500_000_000L
                    }
                    if (pruned.size == state.risingTrails.size) state else state.copy(risingTrails = pruned)
                }
            }
        }
    }

    fun getTelemetry(): AudioTelemetry = audioEngine.telemetry

    fun onKeyPress(rootMidi: Int) {
        val state = _uiState.value
        val expanded = MusicTheory.expandVoicing(
            rootMidi = rootMidi,
            voicing = state.settings.voicingMode,
            scale = state.settings.scaleType
        )
        userPressedVoices[rootMidi] = expanded

        val nowNs = System.nanoTime()
        val nowMs = System.currentTimeMillis()
        var isGuidedHit = false

        if (state.playMode == PlayMode.GUIDED_PRACTICE && state.isPlayingSequence) {
            val piece = state.currentPiece
            if (piece != null) {
                val beat = state.currentBeat
                val matched = piece.notes.any { n ->
                    n.midi == rootMidi && kotlin.math.abs(n.startBeat - beat) <= 0.65f
                }
                if (matched) {
                    isGuidedHit = true
                    _uiState.update { s ->
                        val newStreak = s.guidedStreak + 1
                        s.copy(
                            guidedStreak = newStreak,
                            guidedScore = s.guidedScore + 100 + (newStreak * 15)
                        )
                    }
                }
            }
        }

        val newTrails = mutableListOf<RisingTrailNote>()
        expanded.forEach { midi ->
            audioEngine.noteOn(midi, 0.88f)
            val id = nextTrailId++
            activeTrailIds[midi] = id
            newTrails.add(
                RisingTrailNote(
                    id = id,
                    midi = midi,
                    startTimeNs = nowNs,
                    endTimeNs = null,
                    isGuidedHit = isGuidedHit
                )
            )
            if (state.isRecording) {
                inProgressRecordNotes[midi] = (nowMs - recordStartMs) to 0.88f
            }
        }

        _uiState.update { s ->
            val updatedActive = s.activeMidis + expanded
            s.copy(
                activeMidis = updatedActive,
                risingTrails = (s.risingTrails + newTrails).takeLast(96),
                detectedChordLabel = MusicTheory.detectChordName(updatedActive)
            )
        }
    }

    fun onKeyRelease(rootMidi: Int) {
        val releasedMidis = userPressedVoices.remove(rootMidi) ?: listOf(rootMidi)
        val nowNs = System.nanoTime()
        val nowMs = System.currentTimeMillis()

        releasedMidis.forEach { midi ->
            audioEngine.noteOff(midi)
            if (_uiState.value.isRecording) {
                inProgressRecordNotes.remove(midi)?.let { (startMs, vel) ->
                    val dur = (nowMs - recordStartMs - startMs).coerceAtLeast(80L)
                    recordedEventsBuffer.add(RecordedNoteEvent(midi, startMs, dur, vel))
                }
            }
        }

        val trailIdsToClose = releasedMidis.mapNotNull { activeTrailIds.remove(it) }.toSet()

        _uiState.update { s ->
            val stillHeldElsewhere = userPressedVoices.values.flatten().toSet()
            val updatedActive = (s.activeMidis - releasedMidis.toSet()) + stillHeldElsewhere
            val updatedTrails = s.risingTrails.map { trail ->
                if (trail.id in trailIdsToClose && trail.endTimeNs == null) {
                    trail.copy(endTimeNs = nowNs)
                } else {
                    trail
                }
            }
            s.copy(
                activeMidis = updatedActive,
                risingTrails = updatedTrails,
                detectedChordLabel = MusicTheory.detectChordName(updatedActive)
            )
        }
    }

    fun selectVisualMode(mode: VisualEngineMode) {
        viewModelScope.launch {
            prefsRepo.updateSettings { it.copy(visualMode = mode) }
        }
    }

    fun selectSoundPatch(patch: SoundPatch) {
        audioEngine.setPatch(patch)
        viewModelScope.launch {
            prefsRepo.updateSettings { it.copy(soundPatch = patch) }
        }
    }

    fun toggleSustain() {
        val next = !_uiState.value.settings.sustainOn
        audioEngine.setSustain(next)
        viewModelScope.launch {
            prefsRepo.updateSettings { it.copy(sustainOn = next) }
        }
    }

    fun cycleScaleType() {
        val all = ScaleType.entries
        val next = all[(_uiState.value.settings.scaleType.ordinal + 1) % all.size]
        viewModelScope.launch {
            prefsRepo.updateSettings { it.copy(scaleType = next) }
        }
    }

    fun setScaleType(scale: ScaleType) {
        viewModelScope.launch {
            prefsRepo.updateSettings { it.copy(scaleType = scale) }
        }
    }

    fun cycleVoicingMode() {
        val all = VoicingMode.entries
        val next = all[(_uiState.value.settings.voicingMode.ordinal + 1) % all.size]
        viewModelScope.launch {
            prefsRepo.updateSettings { it.copy(voicingMode = next) }
        }
    }

    fun shiftOctave(delta: Int) {
        val next = (_uiState.value.settings.baseOctave + delta).coerceIn(2, 5)
        viewModelScope.launch {
            prefsRepo.updateSettings { it.copy(baseOctave = next) }
        }
    }

    fun setVisibleOctaves(count: Int) {
        val clamped = count.coerceIn(1, 3)
        viewModelScope.launch {
            prefsRepo.updateSettings { it.copy(visibleOctaves = clamped) }
        }
    }

    fun adjustBpm(bpm: Int) {
        val clamped = bpm.coerceIn(48, 200)
        viewModelScope.launch {
            prefsRepo.updateSettings { it.copy(bpm = clamped) }
        }
    }

    fun toggleKeyLabels() {
        val next = !_uiState.value.settings.showKeyLabels
        viewModelScope.launch {
            prefsRepo.updateSettings { it.copy(showKeyLabels = next) }
        }
    }

    fun toggleHaptics() {
        val next = !_uiState.value.settings.hapticsEnabled
        viewModelScope.launch {
            prefsRepo.updateSettings { it.copy(hapticsEnabled = next) }
        }
    }

    fun setMotionIntensity(value: Float) {
        viewModelScope.launch {
            prefsRepo.updateSettings { it.copy(motionIntensity = value.coerceIn(0.2f, 1f)) }
        }
    }

    fun setWarmthFilter(value: Float) {
        val clamped = value.coerceIn(0.15f, 1f)
        audioEngine.setWarmth(clamped)
        viewModelScope.launch {
            prefsRepo.updateSettings { it.copy(warmthFilter = clamped) }
        }
    }

    fun openRepertoireSheet(open: Boolean) {
        _uiState.update { it.copy(showRepertoireSheet = open) }
    }

    fun openSoundRackSheet(open: Boolean) {
        _uiState.update { it.copy(showSoundRackSheet = open) }
    }

    fun startPiece(piece: RepertoirePiece, mode: PlayMode) {
        stopPlaybackOnly()
        selectSoundPatch(piece.recommendedPatch)
        adjustBpm(piece.bpm)
        viewModelScope.launch {
            prefsRepo.updateSettings { it.copy(visualMode = VisualEngineMode.CASCADE) }
        }
        _uiState.update {
            it.copy(
                currentPiece = piece,
                playMode = mode,
                currentBeat = -1.5f,
                guidedScore = 0,
                guidedStreak = 0,
                showRepertoireSheet = false
            )
        }
        startSequencePlayback()
    }

    fun switchToFreePlay() {
        stopPlaybackOnly()
        _uiState.update {
            it.copy(
                playMode = PlayMode.FREE_PLAY,
                hintMidis = emptySet(),
                currentBeat = 0f
            )
        }
    }

    fun toggleTransportPlayPause() {
        val state = _uiState.value
        if (state.isPlayingSequence) {
            stopPlaybackOnly()
            return
        }
        if (state.playMode == PlayMode.FREE_PLAY) {
            // If user recorded a take, loop it; otherwise launch current repertoire piece in Listen mode
            if (state.recordedTake.isNotEmpty()) {
                _uiState.update { it.copy(playMode = PlayMode.LOOP_TAKE) }
                startLoopTakePlayback()
            } else {
                val piece = state.currentPiece ?: RepertoireLibrary.pieces.first()
                startPiece(piece, PlayMode.GUIDED_LISTEN)
            }
        } else if (state.playMode == PlayMode.LOOP_TAKE) {
            startLoopTakePlayback()
        } else {
            startSequencePlayback()
        }
    }

    fun toggleRecording() {
        val state = _uiState.value
        if (!state.isRecording) {
            stopPlaybackOnly()
            recordedEventsBuffer.clear()
            inProgressRecordNotes.clear()
            recordStartMs = System.currentTimeMillis()
            _uiState.update {
                it.copy(
                    isRecording = true,
                    playMode = PlayMode.FREE_PLAY
                )
            }
        } else {
            val nowMs = System.currentTimeMillis()
            inProgressRecordNotes.forEach { (midi, pair) ->
                val dur = (nowMs - recordStartMs - pair.first).coerceAtLeast(100L)
                recordedEventsBuffer.add(RecordedNoteEvent(midi, pair.first, dur, pair.second))
            }
            inProgressRecordNotes.clear()
            val finalized = recordedEventsBuffer.sortedBy { it.startMs }
            _uiState.update {
                it.copy(
                    isRecording = false,
                    recordedTake = finalized,
                    playMode = if (finalized.isNotEmpty()) PlayMode.LOOP_TAKE else PlayMode.FREE_PLAY
                )
            }
            if (finalized.isNotEmpty()) {
                startLoopTakePlayback()
            }
        }
    }

    fun toggleMetronome() {
        val next = !_uiState.value.metronomeActive
        _uiState.update { it.copy(metronomeActive = next, metronomeBeatIndex = 0) }
        metronomeJob?.cancel()
        if (next) {
            metronomeJob = viewModelScope.launch {
                var beat = 0
                while (isActive) {
                    val bpm = _uiState.value.settings.bpm
                    val intervalMs = (60_000L / bpm).coerceIn(250L, 1500L)
                    audioEngine.triggerMetronome(accent = (beat % 4) == 0)
                    _uiState.update { it.copy(metronomeBeatIndex = beat % 4) }
                    beat++
                    delay(intervalMs)
                }
            }
        }
    }

    private fun startSequencePlayback() {
        playbackJob?.cancel()
        val piece = _uiState.value.currentPiece ?: return
        _uiState.update { it.copy(isPlayingSequence = true) }

        playbackJob = viewModelScope.launch {
            val triggeredNotes = mutableSetOf<Int>()
            val releasedNotes = mutableSetOf<Int>()
            var lastTimeNs = System.nanoTime()

            while (isActive) {
                delay(16L)
                val nowNs = System.nanoTime()
                val dtSec = ((nowNs - lastTimeNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastTimeNs = nowNs

                val state = _uiState.value
                val beatsPerSec = state.settings.bpm / 60f
                val nextBeat = state.currentBeat + dtSec * beatsPerSec
                val totalBeats = piece.totalBeats

                if (nextBeat > totalBeats + 1.5f) {
                    // Loop smoothly from count-in
                    triggeredNotes.clear()
                    releasedNotes.clear()
                    releaseSequenceVoices()
                    _uiState.update { it.copy(currentBeat = -1.5f, hintMidis = emptySet()) }
                    continue
                }

                val hints = piece.notes
                    .filter { n -> (n.startBeat - nextBeat) in -0.1f..0.45f }
                    .map { it.midi }
                    .toSet()

                if (state.playMode == PlayMode.GUIDED_LISTEN) {
                    piece.notes.forEachIndexed { idx, note ->
                        if (idx !in triggeredNotes && nextBeat >= note.startBeat) {
                            triggeredNotes.add(idx)
                            triggerSequencerNoteOn(note.midi, note.velocity)
                        }
                        if (idx in triggeredNotes && idx !in releasedNotes && nextBeat >= note.startBeat + note.durationBeats) {
                            releasedNotes.add(idx)
                            triggerSequencerNoteOff(note.midi)
                        }
                    }
                }

                _uiState.update { it.copy(currentBeat = nextBeat, hintMidis = hints) }
            }
        }
    }

    private fun startLoopTakePlayback() {
        playbackJob?.cancel()
        val take = _uiState.value.recordedTake
        if (take.isEmpty()) return
        val totalDurationMs = (take.maxOf { it.startMs + it.durationMs } + 450L).coerceAtLeast(1000L)
        _uiState.update { it.copy(isPlayingSequence = true) }

        playbackJob = viewModelScope.launch {
            while (isActive) {
                val loopStart = System.currentTimeMillis()
                val fired = mutableSetOf<Int>()
                val ended = mutableSetOf<Int>()

                while (isActive) {
                    val elapsed = System.currentTimeMillis() - loopStart
                    if (elapsed >= totalDurationMs) {
                        releaseSequenceVoices()
                        break
                    }
                    take.forEachIndexed { idx, ev ->
                        if (idx !in fired && elapsed >= ev.startMs) {
                            fired.add(idx)
                            triggerSequencerNoteOn(ev.midi, ev.velocity)
                        }
                        if (idx in fired && idx !in ended && elapsed >= ev.startMs + ev.durationMs) {
                            ended.add(idx)
                            triggerSequencerNoteOff(ev.midi)
                        }
                    }
                    delay(14L)
                }
            }
        }
    }

    private fun triggerSequencerNoteOn(midi: Int, velocity: Float) {
        audioEngine.noteOn(midi, velocity)
        val nowNs = System.nanoTime()
        val id = nextTrailId++
        activeTrailIds[midi] = id
        val trail = RisingTrailNote(id = id, midi = midi, startTimeNs = nowNs, endTimeNs = null)
        _uiState.update { s ->
            val updated = s.activeMidis + midi
            s.copy(
                activeMidis = updated,
                risingTrails = (s.risingTrails + trail).takeLast(96),
                detectedChordLabel = MusicTheory.detectChordName(updated)
            )
        }
    }

    private fun triggerSequencerNoteOff(midi: Int) {
        audioEngine.noteOff(midi)
        val nowNs = System.nanoTime()
        val idToClose = activeTrailIds.remove(midi)
        _uiState.update { s ->
            val userHeld = userPressedVoices.values.flatten().toSet()
            val updated = (s.activeMidis - midi) + userHeld
            val trails = s.risingTrails.map {
                if (it.id == idToClose && it.endTimeNs == null) it.copy(endTimeNs = nowNs) else it
            }
            s.copy(
                activeMidis = updated,
                risingTrails = trails,
                detectedChordLabel = MusicTheory.detectChordName(updated)
            )
        }
    }

    private fun releaseSequenceVoices() {
        val userHeld = userPressedVoices.values.flatten().toSet()
        val toRelease = _uiState.value.activeMidis - userHeld
        toRelease.forEach { audioEngine.noteOff(it) }
        val nowNs = System.nanoTime()
        _uiState.update { s ->
            s.copy(
                activeMidis = userHeld,
                risingTrails = s.risingTrails.map { if (it.endTimeNs == null && it.midi !in userHeld) it.copy(endTimeNs = nowNs) else it },
                detectedChordLabel = MusicTheory.detectChordName(userHeld)
            )
        }
    }

    private fun stopPlaybackOnly() {
        playbackJob?.cancel()
        playbackJob = null
        releaseSequenceVoices()
        _uiState.update { it.copy(isPlayingSequence = false, hintMidis = emptySet()) }
    }

    override fun onCleared() {
        super.onCleared()
        playbackJob?.cancel()
        metronomeJob?.cancel()
        trailPruneJob?.cancel()
        audioEngine.panicAllNotesOff()
        audioEngine.release()
    }
}
