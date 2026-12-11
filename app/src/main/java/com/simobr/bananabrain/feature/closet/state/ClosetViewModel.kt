package com.simobr.bananabrain.feature.closet.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.audio.Sfx
import com.simobr.bananabrain.core.data.repo.LedgerRepository
import com.simobr.bananabrain.core.data.repo.UnlocksRepository
import com.simobr.bananabrain.core.designsystem.component.OutfitCardState
import com.simobr.bananabrain.core.domain.economy.Economy
import com.simobr.bananabrain.core.domain.economy.Purchase
import com.simobr.bananabrain.core.domain.economy.SpendOutcome
import com.simobr.bananabrain.core.domain.rules.GameRules
import com.simobr.bananabrain.core.haptics.HapticKind
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Where the Closet sends the player. */
sealed interface ClosetNav {
    /** "Get peels" in the shortfall dialog: 18 Peels sheet. */
    data object Peels : ClosetNav
}

/**
 * 17 Closet. Wear = Unlocks.equippedOutfit only (tick + sfx_outfit). Buy = the P04 spend
 * transaction (one outfit_{id} insert, refused when owned or short), then auto-equip
 * (double tick + sfx_outfit). This screen never writes the ledger itself.
 */
@HiltViewModel
class ClosetViewModel @Inject constructor(
    private val rules: GameRules,
    private val ledger: LedgerRepository,
    private val unlocks: UnlocksRepository,
    private val economy: Economy,
    private val feedback: Feedback,
) : ViewModel() {

    private val offerId = MutableStateFlow<String?>(null)
    private val navs = Channel<ClosetNav>(Channel.BUFFERED)
    val nav: Flow<ClosetNav> = navs.receiveAsFlow()

    val ui: StateFlow<ClosetUiState?> = combine(ledger.entries, unlocks.unlocks, offerId) { entries, u, offer ->
        ClosetUiMapper.state(entries, u.equippedOutfit, rules.economy, economy, offer)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /** A card: wear it when owned, open the buy dialog when not, nothing when already worn. */
    fun onCard(id: String) {
        val card = ui.value?.cards?.firstOrNull { it.id == id } ?: return
        when (card.state) {
            OutfitCardState.Equipped -> Unit
            OutfitCardState.Owned -> viewModelScope.launch {
                if (unlocks.equip(id)) feedback.event(sound = Sfx.OUTFIT, haptic = HapticKind.TICK)
            }
            is OutfitCardState.ForSale, is OutfitCardState.CantAfford -> {
                feedback.uiTap()
                offerId.value = id
            }
        }
    }

    /** "Buy" in the dialog. */
    fun onBuy() {
        val id = offerId.value ?: return
        viewModelScope.launch {
            when (ledger.spend(Purchase.Outfit(id))) {
                is SpendOutcome.Spent -> {
                    unlocks.equip(id)
                    feedback.event(sound = Sfx.OUTFIT, haptic = HapticKind.DOUBLE_TICK)
                    offerId.value = null
                }
                SpendOutcome.AlreadyOwned -> {
                    unlocks.equip(id)
                    offerId.value = null
                }
                // Short: the dialog already shows the shortfall from the live balance.
                is SpendOutcome.ShortOfPeels, SpendOutcome.NotForSale -> Unit
            }
        }
    }

    /** "Get peels" in the shortfall dialog: closes it and opens 18. */
    fun onGetPeels() {
        feedback.uiTap()
        offerId.value = null
        navs.trySend(ClosetNav.Peels)
    }

    /** "Not now", the scrim, or Back while the dialog is open. */
    fun onDismissOffer() {
        offerId.value = null
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
