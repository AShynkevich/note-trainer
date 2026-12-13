package com.example.note_trainer.training

import com.example.note_trainer.audio.PitchReading
import com.example.note_trainer.music.Pitch
import com.example.note_trainer.music.Saxophone
import com.example.note_trainer.music.WrittenNote

enum class Verdict { CORRECT, SHARP, FLAT, WRONG_NOTE }

data class Grade(
    val verdict: Verdict,
    val cents: Double,
    val detectedLabel: String,
) {
    val isCorrect: Boolean get() = verdict == Verdict.CORRECT
}

/**
 * Compares what the microphone heard (concert pitch) with the note on the staff (written pitch).
 * This is the only place that applies the instrument transposition to a measurement.
 */
class AnswerGrader(
    private val instrument: Saxophone,
    private val anyOctaveMatch: Boolean,
    private val toleranceCents: Double = DEFAULT_TOLERANCE_CENTS,
) {

    fun grade(reading: PitchReading, expected: WrittenNote): Grade {
        val expectedConcertMidi = expected.concertMidi(instrument)
        val pitchMatches = if (anyOctaveMatch) {
            Pitch.pitchClassOf(reading.midi) == Pitch.pitchClassOf(expectedConcertMidi)
        } else {
            reading.midi == expectedConcertMidi
        }

        val verdict = when {
            !pitchMatches -> Verdict.WRONG_NOTE
            reading.cents > toleranceCents -> Verdict.SHARP
            reading.cents < -toleranceCents -> Verdict.FLAT
            else -> Verdict.CORRECT
        }
        return Grade(verdict = verdict, cents = reading.cents, detectedLabel = labelOf(reading.midi))
    }

    private fun labelOf(concertMidi: Int): String =
        WrittenNote.of(instrument.writtenMidi(concertMidi)).label

    companion object {
        const val DEFAULT_TOLERANCE_CENTS: Double = 25.0
    }
}
