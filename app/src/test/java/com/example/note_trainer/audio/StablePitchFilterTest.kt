package com.example.note_trainer.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StablePitchFilterTest {

    private val filter = StablePitchFilter()

    private fun reading(frequencyHz: Double, confidence: Double = 0.95) =
        PitchReading.fromFrequency(frequencyHz, confidence)

    @Test
    fun `a single frame is not enough`() {
        assertNull(filter.accept(reading(440.0)))
    }

    @Test
    fun `three matching frames emit their average`() {
        filter.accept(reading(440.0))
        filter.accept(reading(442.0))
        val settled = filter.accept(reading(444.0))

        assertEquals(442.0, settled?.frequencyHz ?: 0.0, 1e-6)
        assertEquals(69, settled?.midi)
    }

    @Test
    fun `a sliding attack transient is rejected until it settles`() {
        // High note scooping up from a semitone flat.
        assertNull(filter.accept(reading(415.0)))
        assertNull(filter.accept(reading(420.0)))
        assertNull(filter.accept(reading(426.0)))
        filter.accept(reading(440.0))
        filter.accept(reading(441.0))
        val settled = filter.accept(reading(442.0))

        assertEquals(69, settled?.midi)
        assertEquals(441.0, settled?.frequencyHz ?: 0.0, 1e-6)
    }

    @Test
    fun `changing note restarts the window`() {
        // B4 (493.9 Hz) to C5 (523.3 Hz)
        filter.accept(reading(493.9))
        filter.accept(reading(493.9))
        assertNull(filter.accept(reading(523.3)))
        assertNull(filter.accept(reading(523.3)))
        val settled = filter.accept(reading(523.3))

        assertEquals(72, settled?.midi)
    }

    @Test
    fun `frame outside the spread restarts the window`() {
        filter.accept(reading(440.0))
        filter.accept(reading(440.0))
        assertNull(filter.accept(reading(447.0))) // +27 cents, too wide
        filter.accept(reading(446.0))
        filter.accept(reading(445.0))
        val settled = filter.accept(reading(444.0))

        assertEquals(445.0, settled?.frequencyHz ?: 0.0, 1e-6)
    }

    @Test
    fun `an unusable frame clears the window`() {
        filter.accept(reading(440.0))
        filter.accept(reading(440.0))
        assertNull(filter.accept(null))
        assertNull(filter.accept(reading(440.0)))
        assertNull(filter.accept(reading(440.0)))
        assertEquals(69, filter.accept(reading(440.0))?.midi)
    }

    @Test
    fun `reset clears pending frames`() {
        filter.accept(reading(440.0))
        filter.accept(reading(440.0))
        filter.reset()
        assertNull(filter.accept(reading(440.0)))
    }
}
