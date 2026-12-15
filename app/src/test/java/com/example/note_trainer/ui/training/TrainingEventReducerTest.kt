package com.example.note_trainer.ui.training

import com.example.note_trainer.audio.PitchReading
import com.example.note_trainer.audio.PracticeEvent
import com.example.note_trainer.music.BeatStrength
import com.example.note_trainer.music.WrittenNote
import com.example.note_trainer.training.Grade
import com.example.note_trainer.training.Verdict
import org.junit.Assert.assertEquals
import org.junit.Test

class TrainingEventReducerTest {

    private val state = TrainingUiState()

    private fun click(bar: Int, beat: Int, countIn: Boolean = false) = PracticeEvent.Click(
        bar = bar,
        beatInBar = beat,
        strength = BeatStrength.WEAK,
        countIn = countIn,
    )

    @Test
    fun `count-in counts down click by click`() {
        val first = state.reduceClick(click(bar = 0, beat = 0, countIn = true))
        val last = state.reduceClick(click(bar = 0, beat = 3, countIn = true))

        assertEquals(4, first.countInRemaining)
        assertEquals(PracticePhase.COUNT_IN, first.phase)
        assertEquals(1, last.countInRemaining)
    }

    @Test
    fun `first real click ends the count-in`() {
        val running = state.reduceClick(click(bar = 0, beat = 0, countIn = false))

        assertEquals(PracticePhase.RUNNING, running.phase)
        assertEquals(0, running.countInRemaining)
        assertEquals(0, running.beatInBar)
    }

    @Test
    fun `starting a note clears the count-in and the previous verdict`() {
        val counted = state.copy(
            phase = PracticePhase.COUNT_IN,
            countIn = true,
            countInRemaining = 2,
            grade = Grade(Verdict.CORRECT, 0.0, "C5"),
        )

        val next = counted.reduceNoteStarted(WrittenNote.of(67), WrittenNote.of(71))

        assertEquals(PracticePhase.RUNNING, next.phase)
        assertEquals(false, next.countIn)
        assertEquals(0, next.countInRemaining)
        assertEquals(null, next.grade)
        assertEquals("G4", next.currentNote?.label)
        assertEquals("B4", next.nextNote?.label)
    }

    @Test
    fun `a counted hit increments hits only`() {
        val after = state.reduceReading(
            reading = PitchReading(440.0, 69, 0.0, 1.0),
            grade = Grade(Verdict.CORRECT, 0.0, "C5"),
            countedHit = true,
        )
        assertEquals(1, after.stats.hits)
        assertEquals(0, after.stats.misses)
    }

    @Test
    fun `an uncounted reading leaves the stats alone`() {
        val after = state.reduceReading(
            reading = PitchReading(440.0, 69, 0.0, 1.0),
            grade = Grade(Verdict.WRONG_NOTE, 0.0, "A4"),
            countedHit = false,
        )
        assertEquals(0, after.stats.hits)
        assertEquals(0, after.stats.misses)
        assertEquals(Verdict.WRONG_NOTE, after.grade?.verdict)
    }

    @Test
    fun `a hit keeps the current note highlighted`() {
        val afterHit = state.reduceReading(
            reading = PitchReading(440.0, 69, 0.0, 1.0),
            grade = Grade(Verdict.CORRECT, 0.0, "C5"),
            countedHit = true,
        )
        val afterNoise = afterHit.reduceReading(
            reading = PitchReading(440.0, 69, 0.0, 1.0),
            grade = Grade(Verdict.WRONG_NOTE, 0.0, "A4"),
            countedHit = false,
        )
        val nextNote = afterNoise.reduceNoteStarted(WrittenNote.of(67), WrittenNote.of(71))

        assertEquals(true, afterHit.noteHit)
        assertEquals(true, afterNoise.noteHit)
        assertEquals(false, nextNote.noteHit)
    }

    @Test
    fun `session bar excludes count-in bars`() {
        val withCountIn = state.copy(
            config = state.config.copy(countInBars = 1, sessionBars = 20),
        )
        val firstRealBar = withCountIn
            .reduceClick(click(bar = 0, beat = 3, countIn = true))
            .reduceClick(click(bar = 1, beat = 0))
        val secondRealBar = firstRealBar.reduceClick(click(bar = 2, beat = 0))

        assertEquals(1, firstRealBar.sessionBar)
        assertEquals(2, secondRealBar.sessionBar)
    }

    @Test
    fun `a miss increments misses only`() {
        val after = state.reduceMiss()

        assertEquals(0, after.stats.hits)
        assertEquals(1, after.stats.misses)
    }
}
