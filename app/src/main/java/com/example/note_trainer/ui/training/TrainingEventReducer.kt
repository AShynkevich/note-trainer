package com.example.note_trainer.ui.training

import com.example.note_trainer.audio.PitchReading
import com.example.note_trainer.audio.PracticeEvent
import com.example.note_trainer.music.WrittenNote
import com.example.note_trainer.training.Grade

/**
 * Pure state transitions driven by the audio clock. Keeping them out of the ViewModel means the
 * count-in arithmetic and the note bookkeeping can be tested without an engine or a device.
 */
internal fun TrainingUiState.reduceClick(event: PracticeEvent.Click): TrainingUiState {
    val meter = config.timeSignature
    val countInClicks = config.countInBars * meter.clicksPerBar
    val elapsedClicks = event.bar * meter.clicksPerBar + event.beatInBar

    return copy(
        bar = event.bar,
        beatInBar = event.beatInBar,
        countIn = event.countIn,
        countInRemaining = if (event.countIn) {
            (countInClicks - elapsedClicks).coerceAtLeast(0)
        } else {
            0
        },
        phase = if (event.countIn) PracticePhase.COUNT_IN else PracticePhase.RUNNING,
    )
}

internal fun TrainingUiState.reduceNoteStarted(
    note: WrittenNote,
    nextNote: WrittenNote?,
): TrainingUiState = copy(
    currentNote = note,
    nextNote = nextNote,
    phase = PracticePhase.RUNNING,
    grade = null,
    noteHit = false,
    countIn = false,
    countInRemaining = 0,
)

internal fun TrainingUiState.reduceReading(
    reading: PitchReading,
    grade: Grade,
    countedHit: Boolean,
): TrainingUiState = copy(
    reading = reading,
    grade = grade,
    noteHit = noteHit || countedHit,
    stats = if (countedHit) stats.copy(hits = stats.hits + 1) else stats,
)

internal fun TrainingUiState.reduceMiss(): TrainingUiState =
    copy(stats = stats.copy(misses = stats.misses + 1))
