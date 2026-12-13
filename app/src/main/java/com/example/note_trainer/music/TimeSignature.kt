package com.example.note_trainer.music

/** Accent level of a beat inside a bar. */
enum class BeatStrength { STRONG, MEDIUM, WEAK }

/**
 * Time signature ("tact"). The denominator is the click unit: in 6/8 the metronome clicks eighths,
 * so BPM always means clicks of `1/denominator` notes per minute.
 */
data class TimeSignature(val numerator: Int, val denominator: Int) {

    init {
        require(numerator > 0) { "numerator must be positive" }
        require(denominator in SUPPORTED_DENOMINATORS) { "unsupported denominator: $denominator" }
    }

    /** 1/16-grid units in one click: 4 in x/4, 2 in x/8, 1 in x/16. */
    val unitsPerClick: Int get() = NoteDuration.SIXTEENTHS_PER_WHOLE / denominator

    val clicksPerBar: Int get() = numerator

    val barUnits: Int get() = numerator * unitsPerClick

    val label: String get() = "$numerator/$denominator"

    /** Compound meters (x/8 with an x divisible by 3) group in threes: 6/8 = 3+3. */
    val isCompound: Boolean get() = denominator >= 8 && numerator % 3 == 0 && numerator > 3

    fun strengthAt(beatInBar: Int): BeatStrength = when {
        beatInBar == 0 -> BeatStrength.STRONG
        isCompound && beatInBar % 3 == 0 -> BeatStrength.MEDIUM
        else -> BeatStrength.WEAK
    }

    companion object {
        private val SUPPORTED_DENOMINATORS = setOf(2, 4, 8, 16)

        val TWO_FOUR = TimeSignature(2, 4)
        val THREE_FOUR = TimeSignature(3, 4)
        val FOUR_FOUR = TimeSignature(4, 4)
        val THREE_EIGHT = TimeSignature(3, 8)
        val SIX_EIGHT = TimeSignature(6, 8)

        val PRESETS: List<TimeSignature> =
            listOf(TWO_FOUR, THREE_FOUR, FOUR_FOUR, SIX_EIGHT, THREE_EIGHT)

        fun parse(value: String): TimeSignature? {
            val parts = value.split('/')
            if (parts.size != 2) return null
            val numerator = parts[0].toIntOrNull() ?: return null
            val denominator = parts[1].toIntOrNull() ?: return null
            return if (denominator in SUPPORTED_DENOMINATORS) TimeSignature(numerator, denominator) else null
        }
    }
}
