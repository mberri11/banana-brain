package com.simobr.bananabrain.shell

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.bananabrain.core.data.repo.LedgerRepository
import com.simobr.bananabrain.core.data.repo.SettingsRepository
import com.simobr.bananabrain.core.data.repo.UnlocksRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/** 00 splash: stays on screen until settings, unlocks and the ledger have been read once. */
@HiltViewModel
class ShellViewModel @Inject constructor(
    settings: SettingsRepository,
    unlocks: UnlocksRepository,
    ledger: LedgerRepository,
) : ViewModel() {
    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    init {
        viewModelScope.launch {
            settings.settings.first()
            unlocks.unlocks.first()
            ledger.balance.first()
            _ready.value = true
        }
    }
}
