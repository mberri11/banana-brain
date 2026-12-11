package com.simobr.bananabrain.feature.daily.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.audio.Sfx
import com.simobr.bananabrain.core.data.repo.DailyRecorder
import com.simobr.bananabrain.core.data.repo.DailyStateRepository
import com.simobr.bananabrain.core.data.repo.UnlocksRepository
import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.designsystem.theme.BananaMotion
import com.simobr.bananabrain.core.domain.daily.DailyRules
import com.simobr.bananabrain.core.domain.model.localDate
import com.simobr.bananabrain.core.domain.rules.GameRules
import com.simobr.bananabrain.core.haptics.HapticKind
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Duration
import java.time.LocalDate

/** Where a Daily screen sends the player. */
sealed interface DailyNav {
    /** 14 "Start bunch": the bunch of [dateIso] starts (its row is written by the play screen). */
    data class Start(val dateIso: String) : DailyNav

    /** 14 opened on a date already played: 23b instead. */
    data class AlreadyPlayed(val dateIso: String) : DailyNav

    /** 23b opened on a date not played yet: 14 instead. */
    data class NotPlayed(val dateIso: String) : DailyNav

    data object Home : DailyNav
}

/** Time to the next bunch, now and then on every minute (local midnight after [dateIso]). */
internal fun countdown(clock: Clock, dateIso: String): Flow<Duration> = flow {
    while (true) {
        val left = DailyRules.untilNextBunch(clock, dateIso)
        emit(left)
        if (left.isZero) return@flow
        delay(MS_PER_MIN - clock.millis() % MS_PER_MIN)
    }
}

private const val MS_PER_MIN = 60_000L

/**
 * 14 Daily Bunch intro. Shows the date, streak and week from the saved DailyState rows; a date
 * that already has a row is played (finished, left or killed): 23b, never a replay.
 */
@HiltViewModel(assistedFactory = DailyIntroViewModel.Factory::class)
class DailyIntroViewModel @AssistedInject constructor(
    @Assisted args: DailyIntroRoute,
    rules: GameRules,
    daily: DailyStateRepository,
    clock: Clock,
    private val feedback: Feedback,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(args: DailyIntroRoute): DailyIntroViewModel
    }

    private val date: LocalDate = args.dateIso?.let(LocalDate::parse) ?: clock.localDate()
    private val _ui = MutableStateFlow<DailyIntroUiState?>(null)
    val ui: StateFlow<DailyIntroUiState?> = _ui.asStateFlow()
    private val navs = Channel<DailyNav>(Channel.BUFFERED)
    val nav: Flow<DailyNav> = navs.receiveAsFlow()

    /** Set on Start: the row the play screen writes must not send this screen to 23b. */
    private var starting = false

    init {
        viewModelScope.launch {
            daily.all.collect { states ->
                if (starting) return@collect
                if (DailyRules.playedOn(states, date) != null) {
                    navs.trySend(DailyNav.AlreadyPlayed(date.toString()))
                } else {
                    _ui.value = DailyUiMapper.intro(date, states, rules)
                }
            }
        }
    }

    /** "Start bunch": tick + sfx_tap_ui (14 caption). */
    fun onStart() {
        if (starting || _ui.value == null) return
        starting = true
        feedback.uiTap()
        navs.trySend(DailyNav.Start(date.toString()))
    }
}

/**
 * 15 result + streak of the bunch of [DailyResultRoute.dateIso]. On arrival: sfx_daily_done +
 * sfx_kiki_clap; a double tick as the streak flips. No interstitial here, ever.
 */
@HiltViewModel(assistedFactory = DailyResultViewModel.Factory::class)
class DailyResultViewModel @AssistedInject constructor(
    @Assisted private val args: DailyResultRoute,
    private val rules: GameRules,
    private val recorder: DailyRecorder,
    private val daily: DailyStateRepository,
    private val unlocks: UnlocksRepository,
    private val clock: Clock,
    private val feedback: Feedback,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(args: DailyResultRoute): DailyResultViewModel
    }

    private val _ui = MutableStateFlow<DailyResultUiState?>(null)
    val ui: StateFlow<DailyResultUiState?> = _ui.asStateFlow()
    private val navs = Channel<DailyNav>(Channel.BUFFERED)
    val nav: Flow<DailyNav> = navs.receiveAsFlow()

    init {
        viewModelScope.launch {
            val result = recorder.result(args.dateIso)
            if (result == null) {
                navs.trySend(DailyNav.Home)
                return@launch
            }
            val states = daily.all.first()
            val outfit = KikiOutfit.fromContentId(unlocks.unlocks.first().equippedOutfit)
            var celebrated = false
            countdown(clock, args.dateIso).collect { left ->
                _ui.value = DailyUiMapper.result(result, states, rules, outfit, left)
                if (!celebrated) {
                    celebrated = true
                    celebrate()
                }
            }
        }
    }

    private fun celebrate() {
        feedback.event(sound = Sfx.DAILY_DONE)
        feedback.event(sound = Sfx.KIKI_CLAP)
        viewModelScope.launch {
            delay(STREAK_FLIP_AT_MS)
            feedback.event(haptic = HapticKind.DOUBLE_TICK)
        }
    }

    private companion object {
        /** The streak number changes halfway through its flip, after the five rows ticked in. */
        const val STREAK_FLIP_AT_MS =
            BananaMotion.RESULT_ROW_STAGGER_MS * 5L + BananaMotion.STREAK_FLIP_MS / 2L
    }
}

/** 23b the day's bunch is played: today's result, the streak, the countdown, Share, Play Endless. */
@HiltViewModel(assistedFactory = DailyDoneViewModel.Factory::class)
class DailyDoneViewModel @AssistedInject constructor(
    @Assisted args: DailyDoneRoute,
    rules: GameRules,
    recorder: DailyRecorder,
    daily: DailyStateRepository,
    unlocks: UnlocksRepository,
    clock: Clock,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(args: DailyDoneRoute): DailyDoneViewModel
    }

    private val dateIso: String = args.dateIso ?: clock.localDate().toString()
    private val _ui = MutableStateFlow<DailyDoneUiState?>(null)
    val ui: StateFlow<DailyDoneUiState?> = _ui.asStateFlow()
    private val navs = Channel<DailyNav>(Channel.BUFFERED)
    val nav: Flow<DailyNav> = navs.receiveAsFlow()

    init {
        viewModelScope.launch {
            combine(daily.all, unlocks.unlocks, countdown(clock, dateIso)) { states, u, left -> Triple(states, u, left) }
                .collect { (states, u, left) ->
                    val result = recorder.result(dateIso)
                    if (result == null) {
                        navs.trySend(DailyNav.NotPlayed(dateIso))
                        return@collect
                    }
                    _ui.value = DailyUiMapper.done(result, states, rules, KikiOutfit.fromContentId(u.equippedOutfit), left)
                }
        }
    }
}
