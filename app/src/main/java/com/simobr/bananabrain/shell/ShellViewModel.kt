package com.simobr.bananabrain.shell

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.bananabrain.core.data.repo.OnboardingRepository
import com.simobr.bananabrain.feature.onboarding.state.OnboardingRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 00 splash and the start route, decided once: the splash stays only until the first read of the
 * settings DataStore (settings + onboarded), no fixed delay. onboarded false → 01, true → Home.
 */
@HiltViewModel
class ShellViewModel @Inject constructor(onboarding: OnboardingRepository) : ViewModel() {
    private val _startRoute = MutableStateFlow<Any?>(null)

    /** Null until the settings file is read. */
    val startRoute: StateFlow<Any?> = _startRoute.asStateFlow()

    init {
        viewModelScope.launch {
            _startRoute.value = if (onboarding.onboarded.first()) Routes.Home else OnboardingRoute
        }
    }
}
