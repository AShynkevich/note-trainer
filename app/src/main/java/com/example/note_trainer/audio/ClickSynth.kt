package com.example.note_trainer.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/**
 * Synthesises the two click sounds once, at session start, so the audio thread never allocates.
 *
 * Both ticks are deliberately soft: a low fundamental, a small amount of second harmonic, a cosine
 * attack (no hard transient), an exponential body and a cosine fade-out so nothing clicks at the end.
 * The downbeat is a perfect fourth above the other beats and slightly louder; beats 2..n are identical.
 */
object ClickSynth {

    private const val DURATION_MS = 70
    private const val ATTACK_MS = 6
    private const val FADE_OUT_MS = 15
    private const val DECAY_SECONDS = 0.030

    private const val BEAT_HZ = 587.33 // D5
    private const val DOWNBEAT_HZ = 880.0 // A5, a fourth above
    private const val BEAT_GAIN = 0.30
    private const val DOWNBEAT_GAIN = 0.42
    private const val SECOND_HARMONIC = 0.12

    fun render(sampleRate: Int, accent: Boolean): ShortArray {
        val sampleCount = sampleRate * DURATION_MS / 1000
        val attackSamples = (sampleRate * ATTACK_MS / 1000).coerceAtLeast(1)
        val fadeSamples = (sampleRate * FADE_OUT_MS / 1000).coerceAtLeast(1)
        val fadeStart = sampleCount - fadeSamples
        val frequency = if (accent) DOWNBEAT_HZ else BEAT_HZ
        val gain = if (accent) DOWNBEAT_GAIN else BEAT_GAIN

        val out = ShortArray(sampleCount)
        for (i in 0 until sampleCount) {
            val t = i.toDouble() / sampleRate
            val attack = if (i >= attackSamples) 1.0 else cosineRamp(i.toDouble() / attackSamples)
            val release = if (i < fadeStart) 1.0 else cosineRamp((sampleCount - 1 - i).toDouble() / fadeSamples)
            val envelope = exp(-t / DECAY_SECONDS) * attack * release
            val tone = sin(2.0 * PI * frequency * t) +
                SECOND_HARMONIC * sin(4.0 * PI * frequency * t)
            val value = tone * envelope * gain * Short.MAX_VALUE
            out[i] = value.toInt().coerceIn(-32768, 32767).toShort()
        }
        return out
    }

    /** 0..1 raised-cosine ramp: no corner at either end, so the tick never snaps. */
    private fun cosineRamp(fraction: Double): Double {
        val clamped = fraction.coerceIn(0.0, 1.0)
        return 0.5 - 0.5 * cos(PI * clamped)
    }
}
