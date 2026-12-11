package com.simobr.bananabrain.feature.modeunlock.state

import androidx.compose.runtime.Immutable
import com.simobr.bananabrain.core.domain.model.Mode

/**
 * 19a / 19b: Unlock [mode]? for [cost] peels; [balance] = ledger SUM. Short → the shortfall line
 * and "Get peels" (19b). [blitzFlashMs] for Blitz's "Numbers show for 0.6 s".
 */
@Immutable
data class ModeUnlockUiState(val mode: Mode, val cost: Int, val balance: Int, val blitzFlashMs: Long) {
    val shortBy: Int get() = (cost - balance).coerceAtLeast(0)
}

/** Where the dialog sends the player. */
sealed interface ModeUnlockNav {
    /** Unlocked (or owned already): the dialog closes; Home selects the mode (P10). */
    data class Unlocked(val mode: Mode) : ModeUnlockNav

    /** "Get peels": 18 replaces the dialog. */
    data object Peels : ModeUnlockNav

    /** "Not now", the scrim, Back. */
    data object Close : ModeUnlockNav
}
