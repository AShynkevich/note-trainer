package com.example.note_trainer.music

/**
 * Transposing saxophones. The staff always shows the WRITTEN note; the microphone hears the CONCERT
 * note, which is a fixed interval below. Alto sax is the app's default instrument.
 */
enum class Saxophone(val displayName: String, val semitoneShift: Int) {
    SOPRANO("Soprano (B\u266D)", 2),
    ALTO("Alto (E\u266D)", 9),
    TENOR("Tenor (B\u266D)", 14),
    BARITONE("Baritone (E\u266D)", 21),
    ;

    fun concertMidi(writtenMidi: Int): Int = writtenMidi - semitoneShift

    fun writtenMidi(concertMidi: Int): Int = concertMidi + semitoneShift

    companion object {
        /** Written range shared by all saxophones: B\u266D3 .. F\u266F6. */
        const val WRITTEN_LOW_MIDI: Int = 58
        const val WRITTEN_HIGH_MIDI: Int = 90

        const val WRITTEN_LOW_OCTAVE: Int = 3
        const val WRITTEN_HIGH_OCTAVE: Int = 6
    }
}
