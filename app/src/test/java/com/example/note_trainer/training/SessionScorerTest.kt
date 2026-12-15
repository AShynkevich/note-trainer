package com.example.note_trainer.training

import com.example.note_trainer.audio.PitchReading
import com.example.note_trainer.music.NoteStep
import com.example.note_trainer.music.Pitch
import com.example.note_trainer.music.Saxophone
import com.example.note_trainer.music.WrittenNote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionScorerTest {

    private val scorer = SessionScorer()

    /** Written C5 sounds E-flat 4 on the alto sax. */
    private val writtenC5 = NoteStep(startUnits = 0, note = WrittenNote.of(72))

    private fun reading(midi: Int, cents: Double = 0.0): PitchReading = PitchReading(
        frequencyHz = Pitch.frequencyOf(midi),
        midi = midi,
        cents = cents,
        confidence = 1.0,
    )

    @Test
    fun `a correct reading counts as one hit`() {
        scorer.start(Saxophone.ALTO, anyOctaveMatch = false)
        scorer.onNoteStarted(writtenC5)

        val first = requireNotNull(scorer.onReading(reading(63)))
        val second = requireNotNull(scorer.onReading(reading(63)))

        assertTrue(first.countedHit)
        assertFalse("the same note must not score twice", second.countedHit)
        assertEquals(Verdict.CORRECT, first.grade.verdict)
    }

    @Test
    fun `an unanswered note is reported as a miss when the next one starts`() {
        scorer.start(Saxophone.ALTO, anyOctaveMatch = false)
        scorer.onNoteStarted(writtenC5)

        val missed = scorer.onNoteStarted(NoteStep(startUnits = 4, note = WrittenNote.of(74)))

        assertTrue(missed)
    }

    @Test
    fun `an answered note is not reported as a miss`() {
        scorer.start(Saxophone.ALTO, anyOctaveMatch = false)
        scorer.onNoteStarted(writtenC5)
        scorer.onReading(reading(63))

        val missed = scorer.onNoteStarted(NoteStep(startUnits = 4, note = WrittenNote.of(74)))

        assertFalse(missed)
    }

    @Test
    fun `hearing the written pitch instead of the concert pitch is not a hit`() {
        scorer.start(Saxophone.ALTO, anyOctaveMatch = false)
        scorer.onNoteStarted(writtenC5)

        val outcome = requireNotNull(scorer.onReading(reading(72)))

        assertEquals(Verdict.WRONG_NOTE, outcome.grade.verdict)
        assertFalse(outcome.countedHit)
    }

    @Test
    fun `readings are ignored while no note is active`() {
        scorer.start(Saxophone.ALTO, anyOctaveMatch = false)

        assertNull(scorer.onReading(reading(63)))
    }

    @Test
    fun `reset forgets the active note`() {
        scorer.start(Saxophone.ALTO, anyOctaveMatch = false)
        scorer.onNoteStarted(writtenC5)
        scorer.reset()

        assertNull(scorer.onReading(reading(63)))
    }
}
