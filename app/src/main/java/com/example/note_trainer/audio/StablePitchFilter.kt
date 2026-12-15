package com.example.note_trainer.audio

/**
 * Rejects attack transients and passing noise: a pitch is reported only after [requiredFrames]
 * consecutive readings agree on the same note and stay within [maxSpreadCents] of each other.
 *
 * A saxophone high note often starts a semitone or two flat and slides up; grading those first
 * unstable windows is what made high notes look misdetected. Once settled, the emitted reading is
 * the mean of the stable frames, which also smooths the cents readout.
 */
internal class StablePitchFilter(
    private val requiredFrames: Int = STABLE_FRAMES,
    private val maxSpreadCents: Double = MAX_SPREAD_CENTS,
) {

    private val recent = ArrayDeque<PitchReading>()

    fun reset() {
        recent.clear()
    }

    /** Returns a settled reading, or null while the candidate is still changing or too short. */
    fun accept(reading: PitchReading?): PitchReading? {
        if (reading == null || !reading.isUsable) {
            recent.clear()
            return null
        }
        val previous = recent.lastOrNull()
        if (previous != null && previous.midi != reading.midi) recent.clear()
        recent.addLast(reading)
        while (recent.size > requiredFrames) recent.removeFirst()
        if (recent.size < requiredFrames) return null

        val spread = recent.maxOf { it.cents } - recent.minOf { it.cents }
        if (spread > maxSpreadCents) return null

        val frequency = recent.sumOf { it.frequencyHz } / recent.size
        val confidence = recent.minOf { it.confidence }
        return PitchReading.fromFrequency(frequency, confidence)
    }

    companion object {
        const val STABLE_FRAMES: Int = 3
        const val MAX_SPREAD_CENTS: Double = 25.0
    }
}
