package com.example.note_trainer.music

import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Equal-temperament pitch math. A4 = 440 Hz, MIDI 69.
 * Pure Kotlin on purpose: no Android types, no rounding until the caller asks for it.
 */
object Pitch {

    const val A4_MIDI: Int = 69
    const val A4_HZ: Double = 440.0

    private val LN_2: Double = ln(2.0)

    fun frequencyOf(midi: Double): Double = A4_HZ * 2.0.pow((midi - A4_MIDI) / 12.0)

    fun frequencyOf(midi: Int): Double = frequencyOf(midi.toDouble())

    fun midiOf(frequencyHz: Double): Double = A4_MIDI + 12.0 * log2(frequencyHz / A4_HZ)

    fun nearestMidi(frequencyHz: Double): Int = midiOf(frequencyHz).roundToInt()

    /** Signed distance in cents: positive means [frequencyHz] is sharp of [referenceHz]. */
    fun centsBetween(frequencyHz: Double, referenceHz: Double): Double =
        1200.0 * log2(frequencyHz / referenceHz)

    /** Signed distance in cents from the equal-tempered [expectedMidi]. */
    fun centsFromExpected(frequencyHz: Double, expectedMidi: Int): Double =
        centsBetween(frequencyHz, frequencyOf(expectedMidi))

    /** Pitch class 0..11 (C = 0) of a MIDI note, octave-independent. */
    fun pitchClassOf(midi: Int): Int = ((midi % 12) + 12) % 12

    private fun log2(x: Double): Double = ln(x) / LN_2
}
