package com.simobr.bananabrain.feature.home.state

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.data.repo.DailyStateRepository
import com.simobr.bananabrain.core.data.repo.LedgerRepository
import com.simobr.bananabrain.core.data.repo.RunResultRepository
import com.simobr.bananabrain.core.data.repo.UnlocksRepository
import com.simobr.bananabrain.core.domain.economy.Economy
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.model.localDate
import com.simobr.bananabrain.core.domain.rules.GameRules
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import javax.inject.Inject

/** Where Home sends the player. */
sealed interface HomeNav {
    data class Play(val mode: Mode) : HomeNav
    data object Daily : HomeNav
    data class Unlock(val mode: Mode) : HomeNav
    data object Peels : HomeNav
    data object Settings : HomeNav
}

/**
 * 05a / 05b / 23c from real data: balance (ledger SUM), owned modes (unlock_* rows), best per
 * mode (run_result), the Daily streak (daily_state), the equipped outfit. The selected chip lives
 * in this entry's SavedStateHandle; the shell writes [KEY_SELECTED] when 19 unlocks a mode, so
 * Home comes back with the new mode selected.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val handle: SavedStateHandle,
    rules: GameRules,
    ledger: LedgerRepository,
    runs: RunResultRepository,
    daily: DailyStateRepository,
    unlocks: UnlocksRepository,
    economy: Economy,
    clock: Clock,
    private val feedback: Feedback,
) : ViewModel() {

    private val navs = Channel<HomeNav>(Channel.BUFFERED)
    val nav: Flow<HomeNav> = navs.receiveAsFlow()

    private val wanted = handle.getStateFlow(KEY_SELECTED, Mode.ENDLESS.name)

    val ui: StateFlow<HomeUiState?> = combine(ledger.entries, runs.results, daily.all, unlocks.unlocks, wanted) { l, r, d, u, w ->
        HomeUiMapper.state(l, r, d, u.equippedOutfit, Mode.valueOf(w), clock.localDate(), rules, economy)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /** PEEL!: tick + sfx_tap_ui, then the selected mode's run. */
    fun onPeel() {
        val s = ui.value ?: return
        feedback.uiTap()
        navs.trySend(HomeNav.Play(s.selected))
    }

    /** A chip: owned → selected; locked → 19; Daily → 14 (23b instead when today is played). */
    fun onChip(mode: Mode) {
        val chip = ui.value?.chips?.firstOrNull { it.mode == mode } ?: return
        feedback.uiTap()
        when {
            mode == Mode.DAILY -> navs.trySend(HomeNav.Daily)
            chip.look == ChipLook.Locked -> navs.trySend(HomeNav.Unlock(mode))
            else -> handle[KEY_SELECTED] = mode.name
        }
    }

    fun onPeels() {
        feedback.uiTap()
        navs.trySend(HomeNav.Peels)
    }

    fun onSettings() {
        feedback.uiTap()
        navs.trySend(HomeNav.Settings)
    }

    companion object {
        /** Home's selected mode (a Mode name) in its back-stack entry's SavedStateHandle. */
        const val KEY_SELECTED = "home_selected_mode"
        private const val STOP_TIMEOUT_MS = 5_000L
    }
}
