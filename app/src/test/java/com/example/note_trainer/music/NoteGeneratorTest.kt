package com.example.note_trainer.music

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteGeneratorTest {

    private val pool = listOf(60, 62, 64, 65, 67).map { WrittenNote.of(it) }

    @Test
    fun `never repeats the same note twice in a row`() {
        val generator = NoteGenerator(Random(42))
        val sequence = List(300) { generator.next(pool) }

        sequence.zipWithNext().forEach { (first, second) ->
            assertTrue(
                "repeated ${first.label}",
                first.writtenMidi != second.writtenMidi || first.duration != second.duration,
            )
        }
    }

    @Test
    fun `only draws from the candidate pool`() {
        val generator = NoteGenerator(Random(7))
        repeat(500) {
            assertTrue(generator.next(pool) in pool)
        }
    }

    @Test
    fun `single note pool is allowed and stable`() {
        val single = listOf(WrittenNote.of(60))
        val generator = NoteGenerator(Random(1))
        repeat(10) {
            assertEquals(60, generator.next(single).writtenMidi)
        }
    }

    @Test
    fun `accidentals appear when enabled and never leave the sax range`() {
        val topOfRange = listOf(WrittenNote.of(88), WrittenNote.of(89), WrittenNote.of(87))
        val generator = NoteGenerator(Random(1234))
        val draws = List(600) { generator.next(topOfRange, allowAccidentals = true) }

        assertTrue("expected at least one accidental", draws.any { it.accidental != Accidental.NATURAL })
        assertTrue(draws.all { it.writtenMidi <= Saxophone.WRITTEN_HIGH_MIDI })
        assertTrue(draws.all { it.isWithinSaxRange() })
    }

    @Test
    fun `accidentals stay off when disabled`() {
        val generator = NoteGenerator(Random(99))
        repeat(400) {
            assertEquals(Accidental.NATURAL, generator.next(pool, allowAccidentals = false).accidental)
        }
    }
}
