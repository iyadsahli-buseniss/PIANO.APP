package com.example.model

enum class SoundPatch(
    val displayName: String,
    val subtitle: String,
    val tag: String,
    val attackSeconds: Float,
    val decayRate: Float,
    val releaseRate: Float
) {
    CONCERT_GRAND(
        displayName = "Concert Grand",
        subtitle = "Warm acoustic hammers & rich overtones",
        tag = "ACOUSTIC",
        attackSeconds = 0.005f,
        decayRate = 1.65f,
        releaseRate = 6.5f
    ),
    RHODES_MK1(
        displayName = "Rhodes MK-I",
        subtitle = "Bell tine FM sparkle & mellow tremolo",
        tag = "ELECTRIC",
        attackSeconds = 0.004f,
        decayRate = 1.25f,
        releaseRate = 5.0f
    ),
    ANALOG_WARMTH(
        displayName = "Analog Warmth",
        subtitle = "Detuned dual-oscillator studio pad",
        tag = "SYNTH",
        attackSeconds = 0.035f,
        decayRate = 0.65f,
        releaseRate = 2.8f
    ),
    CRYSTAL_CELESTA(
        displayName = "Crystal Celesta",
        subtitle = "Glassy harmonic shimmer & ambient tail",
        tag = "AMBIENT",
        attackSeconds = 0.008f,
        decayRate = 0.95f,
        releaseRate = 2.2f
    )
}

enum class VisualEngineMode(val label: String) {
    CASCADE("Cascade"),
    AURORA("Aurora"),
    SPECTRUM("Spectrum")
}

enum class PlayMode(val label: String) {
    FREE_PLAY("Free Play"),
    GUIDED_LISTEN("Listen"),
    GUIDED_PRACTICE("Practice"),
    LOOP_TAKE("Loop Take")
}

enum class ScaleType(val label: String, val pitchClasses: Set<Int>) {
    OFF("Chromatic", (0..11).toSet()),
    C_MAJOR("C Maj", setOf(0, 2, 4, 5, 7, 9, 11)),
    A_MINOR("A Min", setOf(0, 2, 4, 5, 7, 9, 11)),
    PENTATONIC("Penta", setOf(0, 2, 4, 7, 9)),
    DORIAN("D Dorian", setOf(0, 2, 4, 5, 7, 9, 11)),
    BLUES("C Blues", setOf(0, 3, 5, 6, 7, 10))
}

enum class VoicingMode(val label: String) {
    SINGLE("Single"),
    TRIAD("Triad"),
    SEVENTH("7th")
}

data class RepertoireNote(
    val midi: Int,
    val startBeat: Float,
    val durationBeats: Float,
    val velocity: Float = 0.85f
)

data class RepertoirePiece(
    val id: String,
    val title: String,
    val composer: String,
    val keyLabel: String,
    val bpm: Int,
    val difficulty: String,
    val description: String,
    val recommendedPatch: SoundPatch,
    val notes: List<RepertoireNote>
) {
    val totalBeats: Float
        get() = notes.maxOfOrNull { it.startBeat + it.durationBeats } ?: 16f
}

data class RecordedNoteEvent(
    val midi: Int,
    val startMs: Long,
    val durationMs: Long,
    val velocity: Float = 0.85f
)

data class RisingTrailNote(
    val id: Long,
    val midi: Int,
    val startTimeNs: Long,
    val endTimeNs: Long?,
    val isGuidedHit: Boolean = false
)
