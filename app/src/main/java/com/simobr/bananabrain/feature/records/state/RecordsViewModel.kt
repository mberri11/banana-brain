package com.simobr.bananabrain.feature.records.state

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.bananabrain.core.data.repo.DailyStateRepository
import com.simobr.bananabrain.core.data.repo.RunResultRepository
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.model.localDate
import com.simobr.bananabrain.core.domain.rules.GameRules
import com.simobr.bananabrain.core.domain.rules.KIKI_BEAT_SCORE
import com.simobr.bananabrain.core.domain.stats.Records
import com.simobr.bananabrain.core.domain.stats.RecordsRules
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * 16. [records] = every number; [filter] = the segmented button's mode: games played, average
 * score, times you beat Kiki and the histogram follow it ("current mode filter"). [dailyBoards] =
 * boards in a bunch (Daily best "5/5"). Bars at or above [pinkFrom] are pink.
 */
@Immutable
data class RecordsUiState(
    val records: Records,
    val filter: Mode,
    val dailyBoards: Int,
) {
    val stats get() = records.perMode.getValue(filter)

    /** Pink = beat Kiki: the bins of scores that count in timesBeatKiki (score ≥ [KIKI_BEAT_SCORE]). */
    val pinkFrom: Int get() = KIKI_BEAT_SCORE

    /** Kiki's dashed line sits on his bin, labelled "Kiki 9". */
    val kikiBin: Int get() = KIKI_BEAT_SCORE
}

/** 16 Records from saved runs and Daily days. No sound, no haptic (16 caption). */
@HiltViewModel
class RecordsViewModel @Inject constructor(
    private val handle: SavedStateHandle,
    rules: GameRules,
    runs: RunResultRepository,
    daily: DailyStateRepository,
    clock: Clock,
) : ViewModel() {

    private val filter = handle.getStateFlow(KEY_FILTER, Mode.ENDLESS.name)

    val ui: StateFlow<RecordsUiState?> = combine(
        runs.results,
        daily.all,
        daily.observeKikiDays(KIKI_BEAT_SCORE),
        filter,
    ) { r, d, kikiDays, f ->
        RecordsUiState(
            records = RecordsRules.records(r, d, kikiDays, clock.localDate()),
            filter = Mode.valueOf(f),
            dailyBoards = rules.run.dailyBoards.size,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun onFilter(mode: Mode) {
        handle[KEY_FILTER] = mode.name
    }

    private companion object {
        const val KEY_FILTER = "records_filter"
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
