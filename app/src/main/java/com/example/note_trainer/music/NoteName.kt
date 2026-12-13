package com.example.note_trainer.music

/**
 * The seven diatonic note names. [letterIndex] is the position in the octave (C = 0 .. B = 6) and is
 * what staff geometry uses; [pitchClass] is the semitone position and is what frequency math uses.
 * They differ, and mixing them up is the classic sight-reading bug.
 */
enum class NoteName(
    val letter: Char,
    val letterIndex: Int,
    val pitchClass: Int,
    val solfegeRu: String,
    val solfegeEn: String,
) {
    C('C', 0, 0, "до", "do"),
    D('D', 1, 2, "рэ", "re"),
    E('E', 2, 4, "ми", "mi"),
    F('F', 3, 5, "фа", "fa"),
    G('G', 4, 7, "соль", "sol"),
    A('A', 5, 9, "ля", "la"),
    B('B', 6, 11, "си", "si"),
    ;

    companion object {
        /**
         * Display spelling. Sharps are the default because classical saxophone repertoire is written
         * in sharp keys (G, D, A), but the lowest note of the horn is universally written B♭ rather
         * than A♯, so pitch class 10 is the one flat spelling we use (see D10).
         */
        private val DEFAULT_SPELLINGS: Map<Int, Pair<NoteName, Accidental>> = mapOf(
            0 to (C to Accidental.NATURAL),
            1 to (C to Accidental.SHARP),
            2 to (D to Accidental.NATURAL),
            3 to (D to Accidental.SHARP),
            4 to (E to Accidental.NATURAL),
            5 to (F to Accidental.NATURAL),
            6 to (F to Accidental.SHARP),
            7 to (G to Accidental.NATURAL),
            8 to (G to Accidental.SHARP),
            9 to (A to Accidental.NATURAL),
            10 to (B to Accidental.FLAT),
            11 to (B to Accidental.NATURAL),
        )

        fun spellingOf(pitchClass: Int): Pair<NoteName, Accidental> {
            val pc = ((pitchClass % 12) + 12) % 12
            return DEFAULT_SPELLINGS.getValue(pc)
        }
    }
}

/** Accidentals that alter the pitch but never the staff position. */
enum class Accidental(
    val semitones: Int,
    val symbol: String,
    val smufl: Char,
) {
    NATURAL(0, "", '\uE261'),
    SHARP(1, "\u266F", '\uE262'),
    FLAT(-1, "\u266D", '\uE260'),
}
