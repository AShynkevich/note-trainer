package com.example.note_trainer.music

import kotlin.random.Random

/**
 * Picks the next note to display. Pure and seeded, so drills are reproducible in tests.
 *
 * Two rules from the requirements:
 *  - never the same note twice in a row while alternatives exist;
 *  - accidentals are sprinkled in only when enabled, and never push a note out of the sax range.
 */
class NoteGenerator(private val random: Random = Random.Default) {

    var last: WrittenNote? = null
        private set

    fun reset() {
        last = null
    }

    fun next(candidates: List<WrittenNote>, allowAccidentals: Boolean = false): WrittenNote {
        require(candidates.isNotEmpty()) { "note pool is empty" }
        val distinctPitches = candidates.map { it.writtenMidi to it.duration }.distinct().size

        var picked: WrittenNote
        var attempts = 0
        do {
            val base = candidates[random.nextInt(candidates.size)]
            picked = maybeSharpen(base, allowAccidentals)
            attempts++
        } while (distinctPitches > 1 && attempts < MAX_ATTEMPTS && isRepeat(picked))

        last = picked
        return picked
    }

    private fun isRepeat(candidate: WrittenNote): Boolean {
        val previous = last ?: return false
        return candidate.writtenMidi == previous.writtenMidi && candidate.duration == previous.duration
    }

    private fun maybeSharpen(base: WrittenNote, allowAccidentals: Boolean): WrittenNote {
        if (!allowAccidentals || base.accidental != Accidental.NATURAL) return base
        // Only the sharp keys saxophonists actually read: F#, C#, G#. Sharpening B or E would produce
        // B#/E# — enharmonic to C/F — which reads as a mistake to a beginner ("why is до written as
        // си-диез?"). D#/A# are left out too: E♭/B♭ are the idiomatic spellings on an E♭ instrument.
        if (base.name !in SHARPABLE_NAMES) return base
        if (random.nextFloat() >= ACCIDENTAL_CHANCE) return base
        val sharpened = base.copy(accidental = Accidental.SHARP)
        return if (sharpened.isWithinSaxRange()) sharpened else base
    }

    private companion object {
        const val MAX_ATTEMPTS = 16
        const val ACCIDENTAL_CHANCE = 0.25f
        val SHARPABLE_NAMES = setOf(NoteName.F, NoteName.C, NoteName.G)
    }
}
