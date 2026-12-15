package com.example.note_trainer.ui.training

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MicLevelTest {

    @Test
    fun `silence is an empty bar`() {
        assertEquals(0f, micLevelFraction(0.0), 1e-6f)
    }

    @Test
    fun `the production gate already moves the bar`() {
        assertTrue(micLevelFraction(0.012) > 0.2f)
    }

    @Test
    fun `quiet input is still visible`() {
        assertTrue(micLevelFraction(0.002) > 0.05f)
    }

    @Test
    fun `loud input saturates the bar`() {
        assertEquals(1f, micLevelFraction(0.25), 1e-6f)
        assertEquals(1f, micLevelFraction(1.0), 1e-6f)
    }

    @Test
    fun `the scale is monotonic`() {
        assertTrue(micLevelFraction(0.01) < micLevelFraction(0.05))
        assertTrue(micLevelFraction(0.05) < micLevelFraction(0.15))
    }
}
