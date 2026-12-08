package com.example.data

import com.example.model.RepertoireNote
import com.example.model.RepertoirePiece
import com.example.model.SoundPatch

object RepertoireLibrary {

    val pieces: List<RepertoirePiece> = listOf(
        RepertoirePiece(
            id = "midnight_nocturne",
            title = "Midnight Nocturne",
            composer = "Klavia Studio",
            keyLabel = "A Minor",
            bpm = 92,
            difficulty = "Expressive",
            description = "Flowing cinematic arpeggios paired with a lyrical right-hand motif.",
            recommendedPatch = SoundPatch.CONCERT_GRAND,
            notes = buildMidnightNocturne()
        ),
        RepertoirePiece(
            id = "neon_city_chords",
            title = "Neon Horizon",
            composer = "Studio Pack",
            keyLabel = "C Maj7",
            bpm = 108,
            difficulty = "Groove",
            description = "Lush major-7th voicings and crisp melodic hooks built for cascade visuals.",
            recommendedPatch = SoundPatch.RHODES_MK1,
            notes = buildNeonHorizon()
        ),
        RepertoirePiece(
            id = "clair_motif",
            title = "Moonlight Prelude",
            composer = "Impressionist Study",
            keyLabel = "C Major",
            bpm = 78,
            difficulty = "Gentle",
            description = "Delicate descending thirds and warm pedal resonance.",
            recommendedPatch = SoundPatch.CRYSTAL_CELESTA,
            notes = buildMoonlightPrelude()
        ),
        RepertoirePiece(
            id = "neo_soul_7ths",
            title = "Velvet 7ths",
            composer = "Session Groove",
            keyLabel = "D Dorian",
            bpm = 96,
            difficulty = "Intermediate",
            description = "Syncopated electric piano chords with smooth chromatic color tones.",
            recommendedPatch = SoundPatch.RHODES_MK1,
            notes = buildVelvetSevenths()
        ),
        RepertoirePiece(
            id = "solaris_arpeggio",
            title = "Solaris Pulse",
            composer = "Minimalist Engine",
            keyLabel = "E Minor",
            bpm = 122,
            difficulty = "Kinetic",
            description = "Hypnotic 8th-note motion graphics showcase with rising harmonic shifts.",
            recommendedPatch = SoundPatch.ANALOG_WARMTH,
            notes = buildSolarisPulse()
        )
    )

    private fun buildMidnightNocturne(): List<RepertoireNote> {
        val list = mutableListOf<RepertoireNote>()
        // 4 bars: Am -> F -> C -> G (each bar 4 beats)
        val progressions = listOf(
            listOf(57, 60, 64, 60), // Am
            listOf(53, 57, 60, 57), // F
            listOf(48, 55, 60, 55), // C
            listOf(55, 59, 62, 59)  // G
        )
        val melodies = listOf(
            listOf(Triple(72, 0f, 1.5f), Triple(71, 1.5f, 0.5f), Triple(69, 2f, 2f)),
            listOf(Triple(69, 0f, 1.5f), Triple(67, 1.5f, 0.5f), Triple(65, 2f, 2f)),
            listOf(Triple(67, 0f, 1.5f), Triple(69, 1.5f, 0.5f), Triple(72, 2f, 2f)),
            listOf(Triple(71, 0f, 1.5f), Triple(69, 1.5f, 0.5f), Triple(67, 2f, 2f))
        )
        for (bar in 0 until 4) {
            val offset = bar * 4f
            val arp = progressions[bar]
            for (step in 0 until 4) {
                list.add(RepertoireNote(arp[step], offset + step * 1f, 0.9f, 0.68f))
            }
            for ((midi, relStart, dur) in melodies[bar]) {
                list.add(RepertoireNote(midi, offset + relStart, dur, 0.9f))
            }
        }
        // Final cadence bar on Am
        list.add(RepertoireNote(57, 16f, 3.5f, 0.72f))
        list.add(RepertoireNote(64, 16.5f, 3f, 0.78f))
        list.add(RepertoireNote(69, 17f, 2.5f, 0.92f))
        return list
    }

    private fun buildNeonHorizon(): List<RepertoireNote> {
        val list = mutableListOf<RepertoireNote>()
        // Fmaj7 -> G6 -> Em7 -> Am7
        val chords = listOf(
            listOf(53, 57, 60, 64),
            listOf(55, 59, 62, 64),
            listOf(52, 55, 59, 62),
            listOf(57, 60, 64, 67)
        )
        val hooks = listOf(
            listOf(Pair(72, 0.5f), Pair(71, 1.5f), Pair(69, 2.5f)),
            listOf(Pair(71, 0.5f), Pair(72, 1.5f), Pair(74, 2.5f)),
            listOf(Pair(76, 0.5f), Pair(74, 1.5f), Pair(71, 2.5f)),
            listOf(Pair(72, 0.5f), Pair(69, 1.5f), Pair(67, 2.5f))
        )
        for (bar in 0 until 4) {
            val base = bar * 4f
            chords[bar].forEach { note ->
                list.add(RepertoireNote(note, base, 1.6f, 0.72f))
                list.add(RepertoireNote(note, base + 2f, 1.4f, 0.65f))
            }
            hooks[bar].forEach { (m, beat) ->
                list.add(RepertoireNote(m, base + beat, 0.8f, 0.92f))
            }
        }
        return list
    }

    private fun buildMoonlightPrelude(): List<RepertoireNote> {
        val list = mutableListOf<RepertoireNote>()
        val sequence = listOf(
            Triple(67, 0f, 1.4f), Triple(64, 0f, 1.4f),
            Triple(65, 1.5f, 1.4f), Triple(62, 1.5f, 1.4f),
            Triple(64, 3f, 1.4f), Triple(60, 3f, 1.4f),
            Triple(62, 4.5f, 1.4f), Triple(59, 4.5f, 1.4f),
            Triple(60, 6f, 2f), Triple(55, 6f, 2f),
            Triple(64, 8f, 1.2f), Triple(67, 9f, 1.2f),
            Triple(72, 10f, 2.2f), Triple(60, 10f, 2.2f),
            Triple(71, 12.5f, 1.5f), Triple(69, 14f, 2f),
            Triple(67, 16f, 3f), Triple(55, 16f, 3f)
        )
        sequence.forEach { (m, s, d) ->
            list.add(RepertoireNote(m, s, d, 0.82f))
        }
        return list
    }

    private fun buildVelvetSevenths(): List<RepertoireNote> {
        val list = mutableListOf<RepertoireNote>()
        // Dm9 -> G13 -> Cmaj9 -> A7alt
        val chords = listOf(
            Pair(0f, listOf(50, 53, 57, 60, 64)),
            Pair(2.5f, listOf(55, 59, 62, 65, 69)),
            Pair(4f, listOf(48, 55, 59, 62, 64)),
            Pair(6.5f, listOf(57, 61, 64, 67, 70)),
            Pair(8f, listOf(50, 53, 57, 60, 64)),
            Pair(10.5f, listOf(55, 59, 62, 65)),
            Pair(12f, listOf(48, 52, 55, 59, 62))
        )
        chords.forEach { (beat, notes) ->
            notes.forEachIndexed { idx, m ->
                list.add(RepertoireNote(m, beat + idx * 0.06f, 1.4f, 0.78f))
            }
        }
        val licks = listOf(
            Triple(72, 1.5f, 0.45f), Triple(74, 2.0f, 0.45f),
            Triple(71, 5.5f, 0.45f), Triple(69, 6.0f, 0.45f),
            Triple(72, 9.5f, 0.45f), Triple(76, 10.0f, 0.45f),
            Triple(74, 14.0f, 1.5f)
        )
        licks.forEach { (m, s, d) -> list.add(RepertoireNote(m, s, d, 0.92f)) }
        return list
    }

    private fun buildSolarisPulse(): List<RepertoireNote> {
        val list = mutableListOf<RepertoireNote>()
        val patterns = listOf(
            listOf(52, 59, 64, 67, 71, 67, 64, 59), // Em
            listOf(48, 55, 60, 64, 67, 64, 60, 55), // C
            listOf(55, 62, 67, 71, 74, 71, 67, 62), // G
            listOf(50, 57, 62, 66, 69, 66, 62, 57)  // D
        )
        for (bar in 0 until 4) {
            val base = bar * 4f
            val pattern = patterns[bar]
            for (i in 0 until 8) {
                list.add(
                    RepertoireNote(
                        midi = pattern[i],
                        startBeat = base + i * 0.5f,
                        durationBeats = 0.42f,
                        velocity = if (i % 2 == 0) 0.88f else 0.72f
                    )
                )
            }
        }
        return list
    }
}
