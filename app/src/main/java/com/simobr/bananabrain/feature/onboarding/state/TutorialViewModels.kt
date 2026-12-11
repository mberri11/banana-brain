package com.simobr.bananabrain.feature.onboarding.state

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.audio.PlaySounds
import com.simobr.bananabrain.core.audio.Sfx
import com.simobr.bananabrain.core.data.repo.OnboardingRepository
import com.simobr.bananabrain.core.data.repo.SettingsRepository
import com.simobr.bananabrain.core.data.repo.UnlocksRepository
import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.domain.rules.GameRules
import com.simobr.bananabrain.core.domain.tutorial.Tutorial
import com.simobr.bananabrain.core.domain.tutorial.TutorialEffect
import com.simobr.bananabrain.core.domain.tutorial.TutorialEvent
import com.simobr.bananabrain.core.domain.tutorial.TutorialState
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

/**
 * One tutorial board (02a or 02b) on the pure [Tutorial] reducer. Fixed board, no timer, no lives,
 * no peels, no ads: it reads settings (colour-blind assist) and the equipped outfit, and writes
 * only the onboarded flag, at the end of a first launch (never on a [replay]). Correct = tick +
 * sfx_peel; wrong = heavy + sfx_bonk.
 */
abstract class TutorialBoardViewModel(
    initial: () -> TutorialState,
    private val replay: Boolean,
    private val onboarding: OnboardingRepository,
    settings: SettingsRepository,
    unlocks: UnlocksRepository,
    rules: GameRules,
    private val feedback: Feedback,
) : ViewModel() {

    private val start = initial
    private val board = MutableStateFlow(initial())
    private var pendingNanos = 0L
    private var done = false

    init {
        onboarding.screen(shown = true)
    }

    private val navs = Channel<OnboardingNav>(Channel.BUFFERED)
    val nav: Flow<OnboardingNav> = navs.receiveAsFlow()

    val ui: StateFlow<TutorialUiState?> = combine(board, settings.settings, unlocks.unlocks) { t, s, u ->
        TutorialUiMapper.state(t, KikiOutfit.fromContentId(u.equippedOutfit), s.colourBlindAssist, rules.run.startN)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun onTile(number: Int) = dispatch(TutorialEvent.Tap(number))

    /** One display frame went by: [deltaNanos] of monotonic frame time. */
    fun onFrame(deltaNanos: Long) {
        if (deltaNanos <= 0L) return
        pendingNanos += deltaNanos
        val ms = pendingNanos / NANOS_PER_MS
        if (ms == 0L) return
        pendingNanos -= ms * NANOS_PER_MS
        dispatch(TutorialEvent.Tick(ms))
    }

    fun onSkip() {
        feedback.uiTap()
        finish()
    }

    private fun dispatch(event: TutorialEvent) {
        val step = Tutorial.reduce(board.value, event)
        board.value = step.state
        step.effects.forEach { effect ->
            when (effect) {
                is TutorialEffect.Peeled -> {
                    feedback.event(Sfx.PEEL, HapticKind.TICK, PlaySounds.peelRate(effect.k))
                    if (effect.number == 1) onTappedOne()
                }
                is TutorialEffect.Wrong -> feedback.event(Sfx.BONK, HapticKind.HEAVY)
                TutorialEffect.Finished -> finish()
            }
        }
    }

    /** 02a: 1 was tapped → 02b; this board is ready again for Back from 02b ("restarts 02a"). */
    private fun onTappedOne() {
        navs.trySend(OnboardingNav.Next)
        board.value = start()
    }

    private fun finish() {
        if (done) return
        done = true
        viewModelScope.launch {
            if (!replay) onboarding.finish()
            navs.send(OnboardingNav.Done(replay))
        }
    }

    override fun onCleared() = onboarding.screen(shown = false)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val NANOS_PER_MS = 1_000_000L
    }
}

private fun SavedStateHandle.replay(): Boolean = get<Boolean>(KEY_REPLAY) ?: false

private const val KEY_REPLAY = "replay"

/** 02a Tutorial – tap 1. */
@HiltViewModel
class TutorialTapOneViewModel @Inject constructor(
    handle: SavedStateHandle,
    onboarding: OnboardingRepository,
    settings: SettingsRepository,
    unlocks: UnlocksRepository,
    rules: GameRules,
    feedback: Feedback,
) : TutorialBoardViewModel(Tutorial::start, handle.replay(), onboarding, settings, unlocks, rules, feedback)

/** 02b Tutorial – now 2, then 3. */
@HiltViewModel
class TutorialNextViewModel @Inject constructor(
    handle: SavedStateHandle,
    onboarding: OnboardingRepository,
    settings: SettingsRepository,
    unlocks: UnlocksRepository,
    rules: GameRules,
    feedback: Feedback,
) : TutorialBoardViewModel(Tutorial::afterTapOne, handle.replay(), onboarding, settings, unlocks, rules, feedback)
