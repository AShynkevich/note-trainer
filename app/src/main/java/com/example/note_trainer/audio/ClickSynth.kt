package com.example.note_trainer.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Synthesises the two click sounds once, at session start, so the audio thread never allocates.
 * A short pitched burst with a fast exponential decay reads as a "tick" through a phone speaker.
 */
object ClickSynth {

    private const val DURATION_MS = 40
    private const val ATTACK_MS = 2
    private const val DECAY_SECONDS = 0.009
    private const val NORMAL_GAIN = 0.55
    private const val ACCENT_GAIN = 0.95
    private const val NORMAL_HZ = 1050.0
    private const val ACCENT_HZ = 1560.0

    fun render(sampleRate: Int, accent: Boolean): ShortArray {
        val sampleCount = sampleRate * DURATION_MS / 1000
        val attackSamples = (sampleRate * ATTACK_MS / 1000).coerceAtLeast(1)
        val frequency = if (accent) ACCENT_HZ else NORMAL_HZ
        val gain = if (accent) ACCENT_GAIN else NORMAL_GAIN

        val out = ShortArray(sampleCount)
        for (i in 0 until sampleCount) {
            val t = i.toDouble() / sampleRate
            val envelope = exp(-t / DECAY_SECONDS) * attackWindow(i, attackSamples)
            val tone = sin(2.0 * PI * frequency * t) + 0.35 * sin(4.0 * PI * frequency * t)
            val value = tone * envelope * gain * Short.MAX_VALUE
            out[i] = value.toInt().coerceIn(-32768, 32767).toShort()
        }
        return out
    }

    private fun attackWindow(index: Int, attackSamples: Int): Double =
        if (index >= attackSamples) 1.0 else index.toDouble() / attackSamples
}
