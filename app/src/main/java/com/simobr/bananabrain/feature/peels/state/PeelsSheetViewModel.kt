package com.simobr.bananabrain.feature.peels.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.bananabrain.core.ads.RewardedAds
import com.simobr.bananabrain.core.ads.RewardedResult
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.audio.Sfx
import com.simobr.bananabrain.core.data.repo.LedgerRepository
import com.simobr.bananabrain.core.domain.economy.Economy
import com.simobr.bananabrain.core.domain.rules.GameRules
import com.simobr.bananabrain.core.haptics.HapticKind
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject

/**
 * 18 Peels sheet: everything from the ledger, and the "+3 Watch ad" rewarded placement. The
 * ad_reward row (+3 first of the day, +2 after) is written only from onUserEarnedReward; closed
 * early = nothing. The button is disabled with its 23a / 23e caption whenever no ad may show.
 */
@HiltViewModel
class PeelsSheetViewModel @Inject constructor(
    rules: GameRules,
    private val ledger: LedgerRepository,
    economy: Economy,
    clock: Clock,
    private val rewarded: RewardedAds,
    private val feedback: Feedback,
) : ViewModel() {

    private data class AdUi(val showing: Boolean = false, val snackbar: Boolean = false)

    private val adUi = MutableStateFlow(AdUi())

    val ui: StateFlow<PeelsUiState?> = combine(ledger.entries, rewarded.offer, adUi) { entries, offer, a ->
        PeelsUiMapper.state(entries, rules.economy, economy, clock, offer).copy(adShowing = a.showing, adSnackbar = a.snackbar)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /** "+3 Watch ad" (explicit tap): UI press tick, then the ad; on the reward: sfx_peels_earned + double tick. */
    fun onWatchAd() {
        if (ui.value?.adReady != true) return
        feedback.uiTap()
        adUi.value = AdUi(showing = true)
        viewModelScope.launch {
            val result = rewarded.show(PLACEMENT) { ledger.earnAdReward() }
            adUi.value = AdUi(showing = false, snackbar = result == RewardedResult.NOT_SHOWN)
            if (result == RewardedResult.EARNED) feedback.event(sound = Sfx.PEELS_EARNED, haptic = HapticKind.DOUBLE_TICK)
        }
    }

    /** 23a snackbar: OK, or its 4 s ran out. */
    fun onSnackbarDismiss() = adUi.update { it.copy(snackbar = false) }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val PLACEMENT = "peels"
    }
}
