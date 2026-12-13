package com.example.note_trainer.music

import kotlin.random.Random
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Accidentals are a pedagogical trap if spelled enharmonically: sharpening B gives B# (= C) and
 * sharpening E gives E# (= F). A beginner sees "си-диез" where they expect "до" and thinks the app is
 * broken. Only the sharp keys saxophonists read are generated.
 */
class AccidentalSpellingTest {

    private val pool = listOf(65, 67, 69, 71, 72).map { WrittenNote.of(it) } // F4 G4 A4 B4 C5

    @Test
    fun `only F, C and G are sharpened`() {
        val generator = NoteGenerator(Random(2026))
        val sharpNames = List(800) { generator.next(pool, allowAccidentals = true) }
            .filter { it.accidental == Accidental.SHARP }
            .map { it.name }
            .toSet()

        assertTrue("expected some accidentals", sharpNames.isNotEmpty())
        assertTrue("unexpected sharpened note: $sharpNames", sharpNames.all { it in SHARPABLE })
    }

    @Test
    fun `B and E are never sharpened`() {
        val generator = NoteGenerator(Random(11))
        repeat(800) {
            val note = generator.next(pool, allowAccidentals = true)
            if (note.name == NoteName.B || note.name == NoteName.E) {
                assertTrue("${note.label} must stay natural", note.accidental == Accidental.NATURAL)
            }
        }
    }

    private companion object {
        val SHARPABLE = setOf(NoteName.F, NoteName.C, NoteName.G)
    }
}
