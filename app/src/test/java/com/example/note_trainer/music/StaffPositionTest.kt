package com.example.note_trainer.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StaffPositionTest {

    private fun stepOf(writtenMidi: Int): Int = WrittenNote.of(writtenMidi).staffStep

    @Test
    fun `treble staff landmarks match the domain table`() {
        assertEquals(-4, stepOf(57)) // A3, second ledger below
        assertEquals(-2, stepOf(60)) // C4, first ledger below
        assertEquals(0, stepOf(64)) // E4, bottom line
        assertEquals(2, stepOf(67)) // G4, second line (clef line)
        assertEquals(4, stepOf(71)) // B4, middle line
        assertEquals(6, stepOf(74)) // D5, fourth line
        assertEquals(8, stepOf(77)) // F5, top line
        assertEquals(9, stepOf(79)) // G5, space above the staff
        assertEquals(10, stepOf(81)) // A5, first ledger above
        assertEquals(12, stepOf(84)) // C6, second ledger above
        assertEquals(15, stepOf(90)) // F#6, space above third ledger
    }

    @Test
    fun `even steps are lines and odd steps are spaces`() {
        assertTrue(StaffPosition.isLine(0))
        assertTrue(StaffPosition.isLine(8))
        assertFalse(StaffPosition.isLine(9))
        assertFalse(StaffPosition.isLine(-1))
    }

    @Test
    fun `accidentals never move a note vertically`() {
        val f5 = WrittenNote.of(77)
        val fSharp5 = WrittenNote.of(78)
        assertEquals(f5.staffStep, fSharp5.staffStep)
        assertEquals(5, f5.octave)
        assertEquals(Accidental.SHARP, fSharp5.accidental)
    }

    @Test
    fun `ledger lines are generated outside the staff only`() {
        assertEquals(emptyList<Int>(), StaffPosition.ledgerSteps(8))
        assertEquals(emptyList<Int>(), StaffPosition.ledgerSteps(0))
        assertEquals(listOf(10, 12, 14), StaffPosition.ledgerSteps(15))
        assertEquals(listOf(10), StaffPosition.ledgerSteps(10))
        assertEquals(listOf(-2, -4), StaffPosition.ledgerSteps(-4))
        assertEquals(listOf(-2), StaffPosition.ledgerSteps(-2))
    }

    @Test
    fun `stem direction flips at the middle line`() {
        assertFalse(StaffPosition.stemPointsDown(3))
        assertTrue(StaffPosition.stemPointsDown(4))
    }

    @Test
    fun `deepest sax notes need the expected ledger count`() {
        assertEquals(1, WrittenNote.of(Saxophone.WRITTEN_LOW_MIDI).ledgerSteps.size) // Bb3 -> space below 1 ledger
        assertEquals(3, WrittenNote.of(Saxophone.WRITTEN_HIGH_MIDI).ledgerSteps.size) // F#6
        assertEquals(3, WrittenNote(NoteName.F, Accidental.SHARP, 6).ledgerSteps.size)
    }
}
