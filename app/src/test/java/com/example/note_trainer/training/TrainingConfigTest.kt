package com.example.note_trainer.training

import com.example.note_trainer.music.NoteDuration
import com.example.note_trainer.music.WrittenNote
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * What the drill can actually generate per octave. The pool holds the seven natural spellings of each
 * selected octave (sharps are added later, per note), so a surprise here — e.g. a B3 inside the
 * "first octave" setting — would be a real display bug.
 */
class TrainingConfigTest {

    private fun poolFor(vararg octaves: Int): List<Int> =
        TrainingConfig(
            octaves = octaves.toSet(),
            durations = setOf(NoteDuration.QUARTER),
        ).notePool.map(WrittenNote::writtenMidi).sorted()

    @Test
    fun `octave 4 is the seven naturals from C4 to B4`() {
        assertEquals(listOf(60, 62, 64, 65, 67, 69, 71), poolFor(4))
    }

    @Test
    fun `octave 5 is the seven naturals from C5 to B5`() {
        assertEquals(listOf(72, 74, 76, 77, 79, 81, 83), poolFor(5))
    }

    @Test
    fun `octave 3 keeps only B3 because everything else is below the sax range`() {
        assertEquals(listOf(59), poolFor(3))
    }

    @Test
    fun `octave 6 stops at F sharp 6`() {
        // C6, D6, E6, F6 — G6 would be 91, outside the written range.
        assertEquals(listOf(84, 86, 88, 89), poolFor(6))
    }

    @Test
    fun `default octaves 4 and 5 stay between C4 and B5`() {
        val pool = poolFor(4, 5)
        assertEquals(14, pool.size)
        assertEquals(60, pool.first())
        assertEquals(83, pool.last())
        assertEquals(listOf(59), poolFor(3)) // no B3 leaks into the 4/5 pool
    }

    @Test
    fun `slow tempos down to 20 bpm are kept and anything slower is clamped`() {
        assertEquals(20, TrainingConfig(bpm = 20).sanitized().bpm)
        assertEquals(20, TrainingConfig(bpm = 5).sanitized().bpm)
        assertEquals(TrainingConfig.MAX_BPM, TrainingConfig(bpm = 999).sanitized().bpm)
    }

    @Test
    fun `session length is clamped to 10 through 50 bars`() {
        assertEquals(10, TrainingConfig(sessionBars = 10).sanitized().sessionBars)
        assertEquals(10, TrainingConfig(sessionBars = 3).sanitized().sessionBars)
        assertEquals(50, TrainingConfig(sessionBars = 50).sanitized().sessionBars)
        assertEquals(50, TrainingConfig(sessionBars = 99).sanitized().sessionBars)
        assertEquals(TrainingConfig.DEFAULT_SESSION_BARS, TrainingConfig().sessionBars)
    }

    @Test
    fun `no octave can produce a note outside the written sax range`() {
        val pool = poolFor(3, 4, 5, 6)
        assertEquals(19, pool.size)
        assertEquals(59, pool.min())
        assertEquals(89, pool.max())
        assertEquals(listOf(59, 60, 62, 64, 65, 67, 69, 71), poolFor(3, 4).take(8))
    }
}
