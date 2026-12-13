package com.example.note_trainer.music

/**
 * A note as it appears on the staff: spelling (letter + accidental) plus octave plus duration.
 *
 * The written pitch is what the player reads and fingers; [concertMidi] is what the microphone will
 * hear. See docs/DOMAIN.md.
 */
data class WrittenNote(
    val name: NoteName,
    val accidental: Accidental = Accidental.NATURAL,
    val octave: Int,
    val duration: NoteDuration = NoteDuration.QUARTER,
) {
    /** Written pitch, sounding an interval above the concert pitch. */
    val writtenMidi: Int get() = (octave + 1) * 12 + name.pitchClass + accidental.semitones

    /** Letter-based position in the octave, used for staff geometry (accidentals do not move notes). */
    val diatonicIndex: Int get() = octave * 7 + name.letterIndex

    val staffStep: Int get() = StaffPosition.staffStep(this)

    val ledgerSteps: List<Int> get() = StaffPosition.ledgerSteps(staffStep)

    /** Display label, e.g. "G4", "F♯5". */
    val label: String get() = "${name.letter}${accidental.symbol}$octave"

    /**
     * Solfège label in the given language, e.g. "sol4" / "соль 1-й окт.".
     *
     * Russian notation does not use scientific octave numbers: scientific C4 is "первая октава",
     * C5 "вторая", C3 "малая". Writing "рэ5" for D5 is meaningless to a Russian musician, so the
     * Russian variant names the octave explicitly.
     */
    fun solfegeLabel(russian: Boolean): String =
        if (russian) "${name.solfegeRu} $russianOctaveName" else "${name.solfegeEn}$octave"

    /** Russian octave name for this note's scientific octave. */
    val russianOctaveName: String
        get() = when (octave) {
            0 -> "субконтрокт."
            1 -> "контрокт."
            2 -> "большой окт."
            3 -> "малой окт."
            4 -> "1-й окт."
            5 -> "2-й окт."
            6 -> "3-й окт."
            7 -> "4-й окт."
            else -> "$octave-й окт."
        }

    fun concertMidi(instrument: Saxophone): Int = instrument.concertMidi(writtenMidi)

    fun concertFrequency(instrument: Saxophone): Double = Pitch.frequencyOf(concertMidi(instrument))

    fun isWithinSaxRange(): Boolean = writtenMidi in Saxophone.WRITTEN_LOW_MIDI..Saxophone.WRITTEN_HIGH_MIDI

    companion object {
        /** Builds a note from a written MIDI number, preferring sharp spellings. */
        fun of(writtenMidi: Int, duration: NoteDuration = NoteDuration.QUARTER): WrittenNote {
            val (name, accidental) = NoteName.spellingOf(Pitch.pitchClassOf(writtenMidi))
            return WrittenNote(
                name = name,
                accidental = accidental,
                octave = writtenMidi / 12 - 1,
                duration = duration,
            )
        }
    }
}
