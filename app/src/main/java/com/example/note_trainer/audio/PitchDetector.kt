package com.example.note_trainer.audio

import com.example.note_trainer.music.Pitch
import kotlin.math.sqrt

/** One measurement from the microphone, in concert pitch (not transposed for the instrument). */
data class PitchReading(
    val frequencyHz: Double,
    val midi: Int,
    val cents: Double,
    val confidence: Double,
) {
    val isUsable: Boolean get() = confidence >= MIN_CONFIDENCE && frequencyHz > 0.0

    companion object {
        const val MIN_CONFIDENCE: Double = 0.7

        fun fromFrequency(frequencyHz: Double, confidence: Double): PitchReading {
            val midi = Pitch.nearestMidi(frequencyHz)
            return PitchReading(
                frequencyHz = frequencyHz,
                midi = midi,
                cents = Pitch.centsFromExpected(frequencyHz, midi),
                confidence = confidence,
            )
        }
    }
}

/**
 * YIN pitch detector (de Cheveigné & Kawahara), decimated to ~24 kHz for phone-class CPUs.
 *
 * YIN is the right family for a monophonic saxophone: it is a time-domain period detector, so the
 * strong harmonics of the instrument do not cause the octave errors that FFT peak picking suffers.
 */
class YinPitchDetector(
    private val sampleRate: Int,
    private val threshold: Double = 0.15,
    private val minFrequencyHz: Double = 110.0,
    private val maxFrequencyHz: Double = 1400.0,
) {

    private val decimation: Int = (sampleRate / TARGET_RATE).toInt().coerceAtLeast(1)
    private val effectiveRate: Double = sampleRate.toDouble() / decimation
    private val window: DoubleArray = DoubleArray(ANALYSIS_SAMPLES / decimation)

    /** Detects the fundamental of [samples], or returns null when there is no confident period. */
    fun detect(samples: ShortArray, offset: Int = 0, length: Int = samples.size): PitchReading? {
        val usable = minOf(length, samples.size - offset)
        if (usable < ANALYSIS_SAMPLES) return null

        // Average decimation keeps the signal band-limited enough for period detection.
        var outIndex = 0
        var inIndex = offset
        while (outIndex < window.size && inIndex + decimation <= offset + usable) {
            var sum = 0.0
            for (k in 0 until decimation) sum += samples[inIndex + k].toDouble()
            window[outIndex] = sum / decimation
            outIndex++
            inIndex += decimation
        }
        if (outIndex < window.size) return null

        val maxTau = minOf(window.size / 2, (effectiveRate / minFrequencyHz).toInt())
        val minTau = maxOf(2, (effectiveRate / maxFrequencyHz).toInt())
        if (maxTau <= minTau) return null

        val difference = differenceFunction(window, maxTau)
        val cmnd = cumulativeMeanNormalized(difference, maxTau)

        val tau = firstMinimumBelow(cmnd, minTau, maxTau, threshold) ?: return null
        val refinedTau = parabolicInterpolation(cmnd, tau, minTau, maxTau)
        if (refinedTau <= 0.0) return null

        val frequency = effectiveRate / refinedTau
        if (frequency < minFrequencyHz || frequency > maxFrequencyHz) return null

        val confidence = (1.0 - cmnd[tau]).coerceIn(0.0, 1.0)
        val reading = PitchReading.fromFrequency(frequency, confidence)
        return if (reading.isUsable) reading else null
    }

    private fun differenceFunction(signal: DoubleArray, maxTau: Int): DoubleArray {
        val difference = DoubleArray(maxTau + 1)
        for (tau in 1..maxTau) {
            var sum = 0.0
            val limit = signal.size - tau
            var i = 0
            while (i < limit) {
                val delta = signal[i] - signal[i + tau]
                sum += delta * delta
                i++
            }
            difference[tau] = sum
        }
        return difference
    }

    private fun cumulativeMeanNormalized(difference: DoubleArray, maxTau: Int): DoubleArray {
        val cmnd = DoubleArray(maxTau + 1)
        cmnd[0] = 1.0
        var runningSum = 0.0
        for (tau in 1..maxTau) {
            runningSum += difference[tau]
            cmnd[tau] = if (runningSum <= 1e-12) 1.0 else difference[tau] * tau / runningSum
        }
        return cmnd
    }

    private fun firstMinimumBelow(
        cmnd: DoubleArray,
        minTau: Int,
        maxTau: Int,
        threshold: Double,
    ): Int? {
        var tau = minTau
        while (tau <= maxTau) {
            if (cmnd[tau] < threshold) {
                while (tau + 1 <= maxTau && cmnd[tau + 1] < cmnd[tau]) tau++
                return tau
            }
            tau++
        }
        // Fall back to the global minimum only when it is convincing.
        var best = minTau
        for (candidate in minTau..maxTau) {
            if (cmnd[candidate] < cmnd[best]) best = candidate
        }
        return if (cmnd[best] < FALLBACK_THRESHOLD) best else null
    }

    private fun parabolicInterpolation(cmnd: DoubleArray, tau: Int, minTau: Int, maxTau: Int): Double {
        if (tau <= minTau || tau >= maxTau) return tau.toDouble()
        val left = cmnd[tau - 1]
        val center = cmnd[tau]
        val right = cmnd[tau + 1]
        val denominator = 2.0 * (2.0 * center - left - right)
        if (denominator == 0.0) return tau.toDouble()
        val delta = (right - left) / denominator
        return tau + delta.coerceIn(-0.5, 0.5)
    }

    companion object {
        /** 2048 samples at 48 kHz is ~43 ms: enough for 110 Hz, short enough to feel live. */
        const val ANALYSIS_SAMPLES: Int = 2048
        private const val TARGET_RATE = 24_000.0
        private const val FALLBACK_THRESHOLD = 0.35

        fun rms(samples: ShortArray, offset: Int = 0, length: Int = samples.size): Double {
            if (length <= 0) return 0.0
            var sum = 0.0
            for (i in offset until offset + length) {
                val value = samples[i].toDouble()
                sum += value * value
            }
            return sqrt(sum / length) / Short.MAX_VALUE
        }
    }
}
