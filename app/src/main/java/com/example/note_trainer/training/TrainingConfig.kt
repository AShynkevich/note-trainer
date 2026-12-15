package com.example.note_trainer.training

import com.example.note_trainer.music.NoteDuration
import com.example.note_trainer.music.NoteName
import com.example.note_trainer.music.Saxophone
import com.example.note_trainer.music.TimeSignature
import com.example.note_trainer.music.WrittenNote

/**
 * Everything the drill needs. Immutable: a change produces a new config, which is persisted and used
 * for the next session.
 */
data class TrainingConfig(
    val bpm: Int = 60,
    /** How many bars the drill plays before finishing on its own (10..50). */
    val sessionBars: Int = DEFAULT_SESSION_BARS,
    val timeSignature: TimeSignature = TimeSignature.FOUR_FOUR,
    /** Written octaves to train (3..6). Clamped to the saxophone's written range. */
    val octaves: Set<Int> = setOf(4, 5),
    val durations: Set<NoteDuration> = setOf(NoteDuration.QUARTER),
    val accidentals: Boolean = false,
    val microphoneEnabled: Boolean = false,
    val anyOctaveMatch: Boolean = false,
    val countInBars: Int = 1,
    val instrument: Saxophone = Saxophone.ALTO,
) {

    /** All playable notes of the selected octaves, before randomisation. */
    val notePool: List<WrittenNote> by lazy { buildPool() }

    fun sanitized(): TrainingConfig {
        val safeOctaves = octaves.filter { it in Saxophone.WRITTEN_LOW_OCTAVE..Saxophone.WRITTEN_HIGH_OCTAVE }
            .toSet()
            .ifEmpty { setOf(4) }
        val safeDurations = durations.ifEmpty { setOf(NoteDuration.QUARTER) }
        return copy(
            bpm = bpm.coerceIn(MIN_BPM, MAX_BPM),
            sessionBars = sessionBars.coerceIn(MIN_SESSION_BARS, MAX_SESSION_BARS),
            octaves = safeOctaves,
            durations = safeDurations,
            countInBars = countInBars.coerceIn(0, MAX_COUNT_IN_BARS),
        )
    }

    private fun buildPool(): List<WrittenNote> {
        val notes = mutableListOf<WrittenNote>()
        for (octave in octaves.sorted()) {
            for (name in NoteName.entries) {
                for (duration in durations) {
                    val note = WrittenNote(name = name, octave = octave, duration = duration)
                    if (note.isWithinSaxRange()) notes += note
                }
            }
        }
        return notes
    }

    companion object {
        const val MIN_BPM: Int = 20
        const val MAX_BPM: Int = 208
        const val MIN_SESSION_BARS: Int = 10
        const val MAX_SESSION_BARS: Int = 50
        const val DEFAULT_SESSION_BARS: Int = 20
        const val MAX_COUNT_IN_BARS: Int = 2
    }
}
