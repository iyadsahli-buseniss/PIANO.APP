package com.example

import com.example.audio.MusicTheory
import com.example.model.ScaleType
import com.example.model.VoicingMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicTheoryTest {

    @Test
    fun `detectChordName identifies major and minor seventh chords`() {
        assertEquals("Cmaj7", MusicTheory.detectChordName(setOf(60, 64, 67, 71)))
        assertEquals("Am7", MusicTheory.detectChordName(setOf(57, 60, 64, 67)))
        assertEquals("F Maj", MusicTheory.detectChordName(setOf(53, 57, 60)))
    }

    @Test
    fun `expandVoicing builds diatonic triad in C major`() {
        val triad = MusicTheory.expandVoicing(60, VoicingMode.TRIAD, ScaleType.C_MAJOR)
        assertEquals(listOf(60, 64, 67), triad)
    }

    @Test
    fun `keyHorizontalBounds stays strictly within unit interval`() {
        for (midi in 48..72) {
            val bounds = MusicTheory.keyHorizontalBounds(midi, baseOctave = 3, octaveCount = 2)
            assertNotNull("Expected bounds for midi $midi", bounds)
            val (center, width) = bounds!!
            assertTrue(center in 0f..1f)
            assertTrue(width > 0f && width < 0.2f)
        }
    }
}
