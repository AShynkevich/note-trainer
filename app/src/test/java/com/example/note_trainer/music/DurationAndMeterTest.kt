package com.example.note_trainer.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DurationAndMeterTest {

    @Test
    fun `durations map onto the sixteenth grid`() {
        assertEquals(16, NoteDuration.WHOLE.units)
        assertEquals(8, NoteDuration.HALF.units)
        assertEquals(4, NoteDuration.QUARTER.units)
        assertEquals(2, NoteDuration.EIGHTH.units)
        assertEquals(1, NoteDuration.SIXTEENTH.units)
    }

    @Test
    fun `clicks equal whole fraction times denominator`() {
        val fourFour = TimeSignature.FOUR_FOUR
        val sixEight = TimeSignature.SIX_EIGHT

        assertEquals(4.0, NoteDuration.WHOLE.clicks(fourFour), 0.0)
        assertEquals(2.0, NoteDuration.HALF.clicks(fourFour), 0.0)
        assertEquals(1.0, NoteDuration.QUARTER.clicks(fourFour), 0.0)
        assertEquals(0.5, NoteDuration.EIGHTH.clicks(fourFour), 0.0)
        assertEquals(0.25, NoteDuration.SIXTEENTH.clicks(fourFour), 0.0)

        assertEquals(8.0, NoteDuration.WHOLE.clicks(sixEight), 0.0)
        assertEquals(2.0, NoteDuration.QUARTER.clicks(sixEight), 0.0)
        assertEquals(1.0, NoteDuration.EIGHTH.clicks(sixEight), 0.0)
    }

    @Test
    fun `bar length in units`() {
        assertEquals(16, TimeSignature.FOUR_FOUR.barUnits)
        assertEquals(12, TimeSignature.THREE_FOUR.barUnits)
        assertEquals(12, TimeSignature.SIX_EIGHT.barUnits)
        assertEquals(6, TimeSignature.THREE_EIGHT.barUnits)
    }

    @Test
    fun `accents follow simple and compound rules`() {
        assertEquals(BeatStrength.STRONG, TimeSignature.FOUR_FOUR.strengthAt(0))
        assertEquals(BeatStrength.WEAK, TimeSignature.FOUR_FOUR.strengthAt(1))
        assertEquals(BeatStrength.WEAK, TimeSignature.FOUR_FOUR.strengthAt(3))

        assertEquals(BeatStrength.STRONG, TimeSignature.SIX_EIGHT.strengthAt(0))
        assertEquals(BeatStrength.MEDIUM, TimeSignature.SIX_EIGHT.strengthAt(3))
        assertEquals(BeatStrength.WEAK, TimeSignature.SIX_EIGHT.strengthAt(4))
        assertTrue(TimeSignature.SIX_EIGHT.isCompound)
    }

    @Test
    fun `time signature labels round trip`() {
        for (signature in TimeSignature.PRESETS) {
            assertEquals(signature, TimeSignature.parse(signature.label))
        }
        assertEquals(null, TimeSignature.parse("5/7"))
        assertEquals(null, TimeSignature.parse("garbage"))
    }
}
