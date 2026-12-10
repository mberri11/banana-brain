package com.simobr.bananabrain.core.audio

import kotlin.math.floor

/** docs/SOUND.md rules for the board, pure. */
object PlaySounds {
    /** sfx_peel: rate = 0.9 + 0.04·k for the k-th peel of the level (k from 0), cap 1.3. */
    const val PEEL_RATE_BASE = 0.9f
    const val PEEL_RATE_STEP = 0.04f
    const val PEEL_RATE_CAP = 1.3f

    /** sfx_munch: every 25 % of the banana eaten. */
    const val MUNCH_EVERY = 0.25

    /** [k] = numbers already peeled on this board before this one (tap 1 / tap N is k = 0). */
    fun peelRate(k: Int): Float = minOf(PEEL_RATE_BASE + PEEL_RATE_STEP * k, PEEL_RATE_CAP)

    /**
     * True when the timer moved from [beforeLeftMs] to [afterLeftMs] across a 25 % eaten mark
     * (25, 50, 75 %). Reaching 100 % is "Kiki ate it all", not a munch.
     */
    fun munchCrossed(totalMs: Long, beforeLeftMs: Long, afterLeftMs: Long): Boolean {
        if (totalMs <= 0L || afterLeftMs <= 0L || afterLeftMs >= beforeLeftMs) return false
        fun marks(leftMs: Long) = floor((1.0 - leftMs.toDouble() / totalMs) / MUNCH_EVERY).toInt()
        return marks(afterLeftMs) > marks(beforeLeftMs)
    }
}
