package com.example.note_trainer.audio

import com.example.note_trainer.music.Pitch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The microphone path without a microphone: synthetic waveforms through the same YIN detector the app
 * uses. This is what the old ad-hoc tone screen was for, but deterministic and part of the build.
 */
class YinPitchDetectorTest {

    private val sampleRate = 48_000
    private val detector = YinPitchDetector(sampleRate)

    private fun sine(
        frequencyHz: Double,
        amplitude: Double = 0.5,
        samples: Int = YinPitchDetector.ANALYSIS_SAMPLES,
    ): ShortArray = ShortArray(samples) { index ->
        val value = sin(2.0 * PI * frequencyHz * index / sampleRate) * amplitude * Short.MAX_VALUE
        value.toInt().toShort()
    }

    /** Sax-like tone: strong fundamental plus harmonics, which is what creates octave errors in FFTs. */
    private fun harmonicTone(fundamentalHz: Double): ShortArray {
        val harmonics = doubleArrayOf(1.0, 0.55, 0.35, 0.2, 0.12)
        val norm = harmonics.sum()
        return ShortArray(YinPitchDetector.ANALYSIS_SAMPLES) { index ->
            var value = 0.0
            harmonics.forEachIndexed { h, weight ->
                value += weight * sin(
                    2.0 * PI * fundamentalHz * (h + 1) * index / sampleRate,
                )
            }
            ((value / norm) * 0.7 * Short.MAX_VALUE).toInt().toShort()
        }
    }

    @Test
    fun `detects A4 within a few cents`() {
        val reading = detector.detect(sine(440.0))
        assertNotNull(reading)
        assertEquals(440.0, reading!!.frequencyHz, 0.5)
        assertEquals(69, reading.midi)
        assertTrue("cents=${reading.cents}", abs(reading.cents) < 2.0)
    }

    @Test
    fun `detects the lowest concert note of the alto sax`() {
        // Written Bb3 sounds Db3 = 138.59 Hz.
        val reading = detector.detect(sine(138.59))
        assertNotNull(reading)
        assertEquals(49, reading!!.midi)
        assertEquals(138.59, reading.frequencyHz, 0.5)
    }

    @Test
    fun `detects the top of the range`() {
        val reading = detector.detect(sine(880.0))
        assertNotNull(reading)
        assertEquals(81, reading!!.midi) // A5 concert
    }

    @Test
    fun `reports a sharp reading as positive cents`() {
        val sharp = 440.0 * 2.0.pow(25.0 / 1200.0)
        val reading = detector.detect(sine(sharp))
        assertNotNull(reading)
        assertEquals(25.0, reading!!.cents, 2.0)
        assertTrue(reading.cents > 0)
    }

    @Test
    fun `harmonic rich tone does not produce an octave error`() {
        // Bb3 concert (written G5 on alto).
        val reading = detector.detect(harmonicTone(Pitch.frequencyOf(58)))
        assertNotNull(reading)
        assertEquals(58, reading!!.midi)
        assertEquals(Pitch.frequencyOf(58), reading.frequencyHz, 1.0)
    }

    @Test
    fun `quiet signal is still detected`() {
        val reading = detector.detect(sine(440.0, amplitude = 0.002))
        assertNotNull(reading)
        assertEquals(69, reading!!.midi)
    }

    @Test
    fun `silence produces no reading`() {
        assertNull(detector.detect(ShortArray(YinPitchDetector.ANALYSIS_SAMPLES)))
    }

    @Test
    fun `white noise produces no confident reading`() {
        val random = Random(2026)
        val noise = ShortArray(YinPitchDetector.ANALYSIS_SAMPLES) {
            (random.nextFloat() * 2f - 1f).times(0.3f).times(Short.MAX_VALUE).toInt().toShort()
        }
        assertNull(detector.detect(noise))
    }

    @Test
    fun `works when the device runs at 44 point 1 kHz`() {
        val other = YinPitchDetector(44_100)
        val buffer = ShortArray(YinPitchDetector.ANALYSIS_SAMPLES) { index ->
            (sin(2.0 * PI * 440.0 * index / 44_100) * 0.5 * Short.MAX_VALUE).toInt().toShort()
        }
        val reading = other.detect(buffer)
        assertNotNull(reading)
        assertEquals(440.0, reading!!.frequencyHz, 1.0)
    }

    @Test
    fun `rms measures amplitude correctly`() {
        // A full-scale square-ish signal of +-1 has RMS 1; a sine of amplitude a has a/sqrt(2).
        val quiet = sine(440.0, amplitude = 0.1)
        assertEquals(0.1 / kotlin.math.sqrt(2.0), YinPitchDetector.rms(quiet), 0.005)
    }
}
