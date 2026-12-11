package com.simobr.bananabrain.feature.peels.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.bananabrain.core.data.repo.LedgerRepository
import com.simobr.bananabrain.core.domain.economy.Economy
import com.simobr.bananabrain.core.domain.rules.GameRules
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import javax.inject.Inject

/**
 * 18 Peels sheet: everything from the ledger. "Watch ad" stays visible but disabled with
 * "No ad right now" until the rewarded ad exists (P12; 23a kit decision). Nothing is written here.
 */
@HiltViewModel
class PeelsSheetViewModel @Inject constructor(
    rules: GameRules,
    ledger: LedgerRepository,
    economy: Economy,
    clock: Clock,
) : ViewModel() {

    val ui: StateFlow<PeelsUiState?> = ledger.entries
        .map { PeelsUiMapper.state(it, rules.economy, economy, clock, adAvailable = false) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
