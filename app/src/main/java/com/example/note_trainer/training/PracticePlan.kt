package com.example.note_trainer.training

import com.example.note_trainer.music.NoteGenerator
import com.example.note_trainer.music.NoteStep

/**
 * Expands a [TrainingConfig] into a concrete note timeline on the 1/16-of-a-whole grid.
 *
 * The timeline is generated up front (rather than lazily during playback) so the audio thread never
 * has to wait for the UI: a note is always ready before its frame arrives.
 */
class PracticePlan(
    private val config: TrainingConfig,
    private val generator: NoteGenerator = NoteGenerator(),
) {

    fun buildTimeline(stepCount: Int = DEFAULT_STEP_COUNT): List<NoteStep> {
        val pool = config.notePool
        if (pool.isEmpty()) return emptyList()

        generator.reset()
        val steps = ArrayList<NoteStep>(stepCount)
        var cursorUnits = 0
        repeat(stepCount) {
            val note = generator.next(pool, config.accidentals)
            steps += NoteStep(startUnits = cursorUnits, note = note)
            cursorUnits += note.duration.units
        }
        return steps
    }

    companion object {
        /**
         * ~17 minutes of sixteenth notes at 240 BPM, ~68 minutes of quarters at 60 BPM. Long enough
         * that a practice session never runs out of notes.
         */
        const val DEFAULT_STEP_COUNT: Int = 16_384
    }
}
