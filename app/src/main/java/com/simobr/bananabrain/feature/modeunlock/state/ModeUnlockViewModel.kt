package com.simobr.bananabrain.feature.modeunlock.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.audio.Sfx
import com.simobr.bananabrain.core.data.repo.LedgerRepository
import com.simobr.bananabrain.core.domain.economy.Purchase
import com.simobr.bananabrain.core.domain.economy.SpendOutcome
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.rules.GameRules
import com.simobr.bananabrain.core.haptics.HapticKind
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 19 Mode unlock. "Unlock" = the P04 spend transaction (one unlock_{mode} insert, refused when
 * owned or short): double tick + sfx_unlock. Short → "Get peels" opens 18. Never writes the ledger itself.
 */
@HiltViewModel(assistedFactory = ModeUnlockViewModel.Factory::class)
class ModeUnlockViewModel @AssistedInject constructor(
    @Assisted private val mode: Mode,
    rules: GameRules,
    private val ledger: LedgerRepository,
    private val feedback: Feedback,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(mode: Mode): ModeUnlockViewModel
    }

    private val cost: Int = requireNotNull(rules.economy.unlockCost[mode]) { "$mode is free" }
    private val navs = Channel<ModeUnlockNav>(Channel.BUFFERED)
    val nav: Flow<ModeUnlockNav> = navs.receiveAsFlow()

    val ui: StateFlow<ModeUnlockUiState?> = ledger.balance
        .map { ModeUnlockUiState(mode, cost, it, rules.run.blitzFlashMs) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /** The pink button: "Unlock", or "Get peels" when short. */
    fun onConfirm() {
        val s = ui.value ?: return
        if (s.shortBy > 0) {
            feedback.uiTap()
            navs.trySend(ModeUnlockNav.Peels)
            return
        }
        viewModelScope.launch {
            when (ledger.spend(Purchase.UnlockMode(mode))) {
                is SpendOutcome.Spent -> {
                    feedback.event(sound = Sfx.UNLOCK, haptic = HapticKind.DOUBLE_TICK)
                    navs.trySend(ModeUnlockNav.Unlocked(mode))
                }
                SpendOutcome.AlreadyOwned -> navs.trySend(ModeUnlockNav.Unlocked(mode))
                // Short since the dialog opened: it now shows the shortfall from the live balance.
                is SpendOutcome.ShortOfPeels, SpendOutcome.NotForSale -> Unit
            }
        }
    }

    fun onNotNow() {
        feedback.uiTap()
        navs.trySend(ModeUnlockNav.Close)
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
