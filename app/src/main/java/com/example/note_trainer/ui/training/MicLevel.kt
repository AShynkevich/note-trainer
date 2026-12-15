package com.example.note_trainer.ui.training

import kotlin.math.sqrt

/**
 * Maps microphone RMS (0..1) to a 0..1 level-bar fraction.
 *
 * Square root makes quiet playing visible: full scale is about 0.25 RMS, and the production gate
 * (0.012 RMS) already sits at roughly a fifth of the bar, so a bar that moves at all means the
 * microphone hears something.
 */
internal fun micLevelFraction(rms: Double): Float {
    val linear = (rms * 4.0).coerceIn(0.0, 1.0)
    return sqrt(linear).toFloat()
}
