package com.example.audio

import com.example.model.ScaleType
import com.example.model.VoicingMode
import kotlin.math.pow

object MusicTheory {
    private val noteNames = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    private val whitePitchClasses = setOf(0, 2, 4, 5, 7, 9, 11)

    fun midiToFreq(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    fun midiToName(midi: Int): String {
        val pc = ((midi % 12) + 12) % 12
        val octave = (midi / 12) - 1
        return "${noteNames[pc]}$octave"
    }

    fun midiPitchName(midi: Int): String {
        val pc = ((midi % 12) + 12) % 12
        return noteNames[pc]
    }

    fun isBlackKey(midi: Int): Boolean {
        val pc = ((midi % 12) + 12) % 12
        return pc !in whitePitchClasses
    }

    fun isInScale(midi: Int, scale: ScaleType): Boolean {
        if (scale == ScaleType.OFF) return true
        val pc = ((midi % 12) + 12) % 12
        return pc in scale.pitchClasses
    }

    fun expandVoicing(rootMidi: Int, voicing: VoicingMode, scale: ScaleType): List<Int> {
        if (voicing == VoicingMode.SINGLE) return listOf(rootMidi)
        val scaleMidis = (rootMidi..(rootMidi + 16)).filter { isInScale(it, scale) }
        val rootIdx = scaleMidis.indexOf(rootMidi)
        if (rootIdx == -1 || scale == ScaleType.OFF) {
            return when (voicing) {
                VoicingMode.SINGLE -> listOf(rootMidi)
                VoicingMode.TRIAD -> listOf(rootMidi, rootMidi + 4, rootMidi + 7)
                VoicingMode.SEVENTH -> listOf(rootMidi, rootMidi + 4, rootMidi + 7, rootMidi + 11)
            }
        }
        val notes = mutableListOf(rootMidi)
        if (rootIdx + 2 < scaleMidis.size) notes.add(scaleMidis[rootIdx + 2])
        if (rootIdx + 4 < scaleMidis.size) notes.add(scaleMidis[rootIdx + 4])
        if (voicing == VoicingMode.SEVENTH && rootIdx + 6 < scaleMidis.size) {
            notes.add(scaleMidis[rootIdx + 6])
        }
        return notes
    }

    fun detectChordName(activeMidis: Set<Int>): String {
        if (activeMidis.isEmpty()) return "Ready"
        if (activeMidis.size == 1) {
            val m = activeMidis.first()
            return "${midiToName(m)} · ${midiToFreq(m).toInt()} Hz"
        }
        val sorted = activeMidis.sorted()
        val pitchClasses = sorted.map { ((it % 12) + 12) % 12 }.distinct()
        if (pitchClasses.size == 1) {
            return "${midiPitchName(sorted.first())} Oct"
        }
        for (root in pitchClasses) {
            val intervals = pitchClasses.map { (it - root + 12) % 12 }.toSet()
            val rootName = noteNames[root]
            when {
                intervals == setOf(0, 4, 7, 11) -> return "${rootName}maj7"
                intervals == setOf(0, 3, 7, 10) -> return "${rootName}m7"
                intervals == setOf(0, 4, 7, 10) -> return "${rootName}7"
                intervals == setOf(0, 4, 7, 9) -> return "${rootName}6"
                intervals == setOf(0, 2, 4, 7, 11) -> return "${rootName}maj9"
                intervals == setOf(0, 4, 7) -> return "${rootName} Maj"
                intervals == setOf(0, 3, 7) -> return "${rootName} Min"
                intervals == setOf(0, 5, 7) -> return "${rootName}sus4"
                intervals == setOf(0, 2, 7) -> return "${rootName}sus2"
                intervals == setOf(0, 3, 6) -> return "${rootName}dim"
                intervals == setOf(0, 4, 8) -> return "${rootName}aug"
                intervals == setOf(0, 7) -> return "${rootName}5"
            }
        }
        return sorted.take(3).joinToString(" · ") { midiPitchName(it) }
    }

    fun whiteKeysInRange(baseOctave: Int, octaveCount: Int): List<Int> {
        val startMidi = (baseOctave + 1) * 12
        val endMidi = startMidi + octaveCount * 12
        return (startMidi..endMidi).filter { !isBlackKey(it) }
    }

    fun blackKeysInRange(baseOctave: Int, octaveCount: Int): List<Int> {
        val startMidi = (baseOctave + 1) * 12
        val endMidi = startMidi + octaveCount * 12
        return (startMidi until endMidi).filter { isBlackKey(it) }
    }

    /**
     * Returns normalized [0f..1f] horizontal center and width of a MIDI key relative to the
     * visible keyboard range, or null if outside the visible range.
     */
    fun keyHorizontalBounds(midi: Int, baseOctave: Int, octaveCount: Int): Pair<Float, Float>? {
        val whiteKeys = whiteKeysInRange(baseOctave, octaveCount)
        if (whiteKeys.isEmpty()) return null
        val minMidi = whiteKeys.first()
        val maxMidi = whiteKeys.last()
        if (midi < minMidi || midi > maxMidi) return null

        val whiteCount = whiteKeys.size.toFloat()
        val whiteWidth = 1f / whiteCount

        if (!isBlackKey(midi)) {
            val idx = whiteKeys.indexOf(midi)
            if (idx < 0) return null
            val center = (idx + 0.5f) * whiteWidth
            return center to (whiteWidth * 0.84f)
        } else {
            val prevWhiteIdx = whiteKeys.indexOf(midi - 1)
            if (prevWhiteIdx < 0) return null
            val boundaryX = (prevWhiteIdx + 1) * whiteWidth
            val pc = ((midi % 12) + 12) % 12
            val offset = when (pc) {
                1, 6 -> -0.06f * whiteWidth
                3, 10 -> 0.06f * whiteWidth
                else -> 0f
            }
            return (boundaryX + offset) to (whiteWidth * 0.54f)
        }
    }
}
