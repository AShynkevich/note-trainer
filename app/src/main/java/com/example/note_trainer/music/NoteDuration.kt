package com.example.note_trainer.music

/** Exact durations, expressed as a fraction of a whole note. Never use a float for these. */
enum class NoteDuration(
    val wholeNumerator: Int,
    val wholeDenominator: Int,
    val label: String,
    val russianName: String,
    val isHollow: Boolean,
    val flags: Int,
) {
    WHOLE(1, 1, "1", "целая", isHollow = true, flags = 0),
    HALF(1, 2, "1/2", "половинная", isHollow = true, flags = 0),
    QUARTER(1, 4, "1/4", "четвертная", isHollow = false, flags = 0),
    EIGHTH(1, 8, "1/8", "восьмая", isHollow = false, flags = 1),
    SIXTEENTH(1, 16, "1/16", "шестнадцатая", isHollow = false, flags = 2),
    ;

    /** Length on the integer 1/16-of-a-whole grid used by the metronome timeline. */
    val units: Int get() = SIXTEENTHS_PER_WHOLE * wholeNumerator / wholeDenominator

    /**
     * How many metronome clicks this note lasts: `wholeFraction * denominator`.
     * May be fractional (an eighth note in 4/4 is half a click) — do not round it.
     */
    fun clicks(timeSignature: TimeSignature): Double =
        units.toDouble() / timeSignature.unitsPerClick

    companion object {
        const val SIXTEENTHS_PER_WHOLE: Int = 16
    }
}
