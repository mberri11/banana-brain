package com.simobr.bananabrain.feature.onboarding.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.audio.Sfx
import com.simobr.bananabrain.core.data.repo.OnboardingRepository
import com.simobr.bananabrain.core.data.repo.UnlocksRepository
import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.domain.rules.KIKI_BEAT_SCORE
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 01. Show me → 02a; Skip → onboarded = true, then Home (P12 puts 03 in between). Buttons = tick +
 * sfx_tap_ui (LOGIC "UI press"); sfx_kiki_chatter when the bubble pops. Reads the equipped outfit;
 * writes only the onboarded flag.
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val onboarding: OnboardingRepository,
    unlocks: UnlocksRepository,
    private val feedback: Feedback,
) : ViewModel() {

    init {
        onboarding.screen(shown = true)
    }

    private val navs = Channel<OnboardingNav>(Channel.BUFFERED)
    val nav: Flow<OnboardingNav> = navs.receiveAsFlow()

    val ui: StateFlow<OnboardingUiState?> = unlocks.unlocks
        .map { OnboardingUiState(KikiOutfit.fromContentId(it.equippedOutfit), KIKI_BEAT_SCORE) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun onShowMe() {
        feedback.uiTap()
        navs.trySend(OnboardingNav.Tutorial)
    }

    fun onSkip() {
        feedback.uiTap()
        viewModelScope.launch {
            onboarding.finish()
            navs.send(OnboardingNav.Done(replay = false))
        }
    }

    /** The bubble popped (300 ms in). */
    fun onBubblePop() = feedback.event(sound = Sfx.KIKI_CHATTER)

    override fun onCleared() = onboarding.screen(shown = false)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
