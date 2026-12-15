package com.example.note_trainer.ui.training

import androidx.annotation.StringRes
import com.example.note_trainer.audio.PitchReading
import com.example.note_trainer.music.WrittenNote
import com.example.note_trainer.training.Grade
import com.example.note_trainer.training.TrainingConfig

enum class PracticePhase { IDLE, COUNT_IN, RUNNING }

enum class MicStatus { OFF, READY, LISTENING, PERMISSION_DENIED, UNAVAILABLE }

data class PracticeStats(val hits: Int = 0, val misses: Int = 0) {
    val attempts: Int get() = hits + misses
    val accuracyPercent: Int get() = if (attempts == 0) 0 else (hits * 100) / attempts
}

/** Single immutable state rendered by the training and settings screens. */
data class TrainingUiState(
    val config: TrainingConfig = TrainingConfig(),
    val phase: PracticePhase = PracticePhase.IDLE,
    val currentNote: WrittenNote? = null,
    val nextNote: WrittenNote? = null,
    val bar: Int = 0,
    val beatInBar: Int = -1,
    val countIn: Boolean = false,
    /** Beats left before the first note, 0 when not counting in. */
    val countInRemaining: Int = 0,
    val stats: PracticeStats = PracticeStats(),
    val reading: PitchReading? = null,
    val grade: Grade? = null,
    /** True once the current note has been played correctly; keeps the staff green until the next note. */
    val noteHit: Boolean = false,
    val micStatus: MicStatus = MicStatus.OFF,
    /** Live microphone input level, 0..1, for the level bar; 0 when not listening. */
    val micLevel: Float = 0f,
    @StringRes val message: Int? = null,
) {
    val isActive: Boolean get() = phase != PracticePhase.IDLE
    val isRunning: Boolean get() = phase == PracticePhase.RUNNING
    /** 1-based bar inside the drill, excluding the count-in bars. */
    val sessionBar: Int get() = (bar - config.countInBars).coerceAtLeast(0) + 1
}
