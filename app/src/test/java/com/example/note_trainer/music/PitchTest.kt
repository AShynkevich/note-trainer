package com.example.note_trainer.music

import org.junit.Assert.assertEquals
import org.junit.Test

class PitchTest {

    @Test
    fun `A4 is 440 Hz`() {
        assertEquals(440.0, Pitch.frequencyOf(69), 1e-9)
    }

    @Test
    fun `middle C is 261 point 63 Hz`() {
        assertEquals(261.6256, Pitch.frequencyOf(60), 1e-3)
    }

    @Test
    fun `midi and frequency round trip`() {
        for (midi in 21..108) {
            assertEquals(midi.toDouble(), Pitch.midiOf(Pitch.frequencyOf(midi)), 1e-9)
        }
    }

    @Test
    fun `one semitone is one hundred cents`() {
        assertEquals(100.0, Pitch.centsBetween(Pitch.frequencyOf(70), Pitch.frequencyOf(69)), 1e-9)
        assertEquals(-100.0, Pitch.centsBetween(Pitch.frequencyOf(68), Pitch.frequencyOf(69)), 1e-9)
    }

    @Test
    fun `partially sharp reading is positive cents`() {
        val slightlySharp = Pitch.frequencyOf(69) * 1.01
        assertEquals(17.2, Pitch.centsFromExpected(slightlySharp, 69), 0.2)
    }

    @Test
    fun `written C5 on alto sax sounds E flat 4`() {
        val writtenC5 = WrittenNote.of(72)
        assertEquals(63, writtenC5.concertMidi(Saxophone.ALTO))
        assertEquals(311.127, writtenC5.concertFrequency(Saxophone.ALTO), 0.01)
    }

    @Test
    fun `alto sax written range is B flat 3 to F sharp 6`() {
        val low = WrittenNote.of(Saxophone.WRITTEN_LOW_MIDI)
        val high = WrittenNote.of(Saxophone.WRITTEN_HIGH_MIDI)
        assertEquals("B\u266D3", low.label)
        assertEquals("F\u266F6", high.label)
        assertEquals(49, low.concertMidi(Saxophone.ALTO))
        assertEquals(81, high.concertMidi(Saxophone.ALTO))
    }
}
