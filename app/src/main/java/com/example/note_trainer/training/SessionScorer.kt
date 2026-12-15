package com.example.note_trainer.training

import com.example.note_trainer.audio.PitchReading
import com.example.note_trainer.music.NoteStep
import com.example.note_trainer.music.Saxophone

/** Result of grading one microphone reading: the verdict plus whether it scored a hit. */
internal data class ReadingOutcome(val grade: Grade, val countedHit: Boolean)

/**
 * Tracks the note the player is supposed to be playing and turns microphone readings into verdicts.
 *
 * One note can be scored once: the first correct reading counts as a hit, a note that ends without one
 * counts as a miss. Keeping this out of the ViewModel makes the rule testable without Compose.
 */
internal class SessionScorer {

    private var grader: AnswerGrader? = null
    private var activeStep: NoteStep? = null
    private var scoredCurrentStep = false

    fun start(instrument: Saxophone, anyOctaveMatch: Boolean) {
        grader = AnswerGrader(instrument, anyOctaveMatch)
        activeStep = null
        scoredCurrentStep = false
    }

    fun reset() {
        grader = null
        activeStep = null
        scoredCurrentStep = false
    }

    /**
     * Moves the scorer to [step].
     *
     * @return true when the previous note ended unanswered, so the caller can count a miss.
     */
    fun onNoteStarted(step: NoteStep): Boolean {
        val previousWasMissed = activeStep != null && !scoredCurrentStep
        activeStep = step
        scoredCurrentStep = false
        return previousWasMissed
    }

    /** Grades [reading] against the active note, or returns null when nothing is being played. */
    fun onReading(reading: PitchReading): ReadingOutcome? {
        val step = activeStep ?: return null
        val currentGrader = grader ?: return null

        val grade = currentGrader.grade(reading, step.note)
        val countedHit = grade.isCorrect && !scoredCurrentStep
        if (countedHit) scoredCurrentStep = true
        return ReadingOutcome(grade = grade, countedHit = countedHit)
    }
}
