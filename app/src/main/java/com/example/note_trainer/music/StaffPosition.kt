package com.example.note_trainer.music

/**
 * Treble-clef geometry, expressed in "staff steps": half the distance between two staff lines,
 * measured from the bottom line (E4 = 0). Even steps are lines, odd steps are spaces.
 */
object StaffPosition {

    /** Diatonic index of E4 (the bottom line): octave * 7 + letterIndex. */
    const val E4_DIATONIC: Int = 30

    const val BOTTOM_LINE_STEP: Int = 0
    const val TOP_LINE_STEP: Int = 8
    const val LINE_COUNT: Int = 5

    /** Middle line, from which stem direction is decided. */
    const val MIDDLE_LINE_STEP: Int = 4

    fun staffStep(note: WrittenNote): Int = note.diatonicIndex - E4_DIATONIC

    fun isLine(step: Int): Boolean = step % 2 == 0

    fun stemPointsDown(step: Int): Boolean = step >= MIDDLE_LINE_STEP

    /**
     * Ledger lines needed for [step], in staff steps. Staff lines themselves are excluded, so a note
     * inside the staff returns an empty list and F#6 (step 15) returns [10, 12, 14].
     */
    fun ledgerSteps(step: Int): List<Int> = when {
        step > TOP_LINE_STEP -> (TOP_LINE_STEP + 2..step step 2).toList()
        step < BOTTOM_LINE_STEP -> (BOTTOM_LINE_STEP - 2 downTo step step 2).toList()
        else -> emptyList()
    }
}
