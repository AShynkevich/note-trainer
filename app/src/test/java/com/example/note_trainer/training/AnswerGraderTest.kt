package com.example.note_trainer.training

import com.example.note_trainer.audio.PitchReading
import com.example.note_trainer.music.Pitch
import com.example.note_trainer.music.Saxophone
import com.example.note_trainer.music.WrittenNote
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Test

class AnswerGraderTest {

    private val strictGrader = AnswerGrader(Saxophone.ALTO, anyOctaveMatch = false)
    private val lenientGrader = AnswerGrader(Saxophone.ALTO, anyOctaveMatch = true)

    private fun reading(midi: Int, cents: Double = 0.0): PitchReading = PitchReading(
        frequencyHz = Pitch.frequencyOf(midi) * 2.0.pow(cents / 1200.0),
        midi = midi,
        cents = cents,
        confidence = 1.0,
    )

    @Test
    fun `concert pitch of a written C5 is graded correct`() {
        val writtenC5 = WrittenNote.of(72)
        assertEquals(63, writtenC5.concertMidi(Saxophone.ALTO))
        assertEquals(Verdict.CORRECT, strictGrader.grade(reading(63), writtenC5).verdict)
    }

    @Test
    fun `hearing the written pitch instead of concert is a wrong note`() {
        // The classic transposition bug: C5 written sounds Eb4. Hearing C5 must not pass.
        val writtenC5 = WrittenNote.of(72)
        assertEquals(Verdict.WRONG_NOTE, strictGrader.grade(reading(72), writtenC5).verdict)
    }

    @Test
    fun `sharp and flat readings are reported with their direction`() {
        val expected = WrittenNote.of(67) // G4 written -> Bb3 concert (58)
        assertEquals(Verdict.SHARP, strictGrader.grade(reading(58, cents = 30.0), expected).verdict)
        assertEquals(Verdict.FLAT, strictGrader.grade(reading(58, cents = -30.0), expected).verdict)
        assertEquals(Verdict.CORRECT, strictGrader.grade(reading(58, cents = 10.0), expected).verdict)
    }

    @Test
    fun `any octave mode accepts the same pitch class one octave away`() {
        val expected = WrittenNote.of(72) // concert Eb4 = 63
        assertEquals(Verdict.WRONG_NOTE, strictGrader.grade(reading(75), expected).verdict)
        assertEquals(Verdict.CORRECT, lenientGrader.grade(reading(75), expected).verdict)
    }

    @Test
    fun `detected label is reported in written pitch`() {
        val expected = WrittenNote.of(72)
        val grade = strictGrader.grade(reading(63), expected)
        assertEquals("C5", grade.detectedLabel)
    }
}
