package com.simobr.bananabrain.feature.consent.state

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.bananabrain.core.ads.AdSdk
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.data.repo.OnboardingRepository
import com.simobr.bananabrain.core.data.repo.UnlocksRepository
import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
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
import kotlinx.serialization.Serializable
import javax.inject.Inject

/** 03 Ads explainer: first launch only, after the tutorial or Skip (never on a Settings replay). */
@Serializable
data object AdsExplainerRoute

/** 03: Kiki in the equipped look; [busy] while consent is being asked (04 is Google's form over 03). */
@Immutable
data class AdsExplainerUiState(val outfit: KikiOutfit, val busy: Boolean)

/** Where 03 sends the player. */
sealed interface AdsExplainerNav {
    /** Consent done (form closed, not needed, or failed): 05 Home. The game works without ads. */
    data object Home : AdsExplainerNav
}

/**
 * 03. No ad SDK call happens before Continue. Continue → requestConsentInfoUpdate → Google's
 * form if required (04) → MobileAds.initialize() once if canRequestAds() → Home. 03 counts as an
 * onboarding screen: no full-screen ad while it (or the form over it) is up.
 */
@HiltViewModel
class AdsExplainerViewModel @Inject constructor(
    private val onboarding: OnboardingRepository,
    unlocks: UnlocksRepository,
    private val ads: AdSdk,
    private val feedback: Feedback,
) : ViewModel() {

    init {
        onboarding.screen(shown = true)
    }

    private val busy = MutableStateFlow(false)
    private val navs = Channel<AdsExplainerNav>(Channel.BUFFERED)
    val nav: Flow<AdsExplainerNav> = navs.receiveAsFlow()

    val ui: StateFlow<AdsExplainerUiState?> = combine(unlocks.unlocks, busy) { u, b ->
        AdsExplainerUiState(KikiOutfit.fromContentId(u.equippedOutfit), b)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /** Continue: tick + sfx_tap_ui (LOGIC "UI press"), then consent; a second tap does nothing. */
    fun onContinue() {
        if (busy.value) return
        busy.value = true
        feedback.uiTap()
        viewModelScope.launch {
            ads.gatherConsent()
            navs.send(AdsExplainerNav.Home)
        }
    }

    override fun onCleared() = onboarding.screen(shown = false)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
