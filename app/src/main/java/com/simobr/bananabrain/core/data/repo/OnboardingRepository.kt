package com.simobr.bananabrain.core.data.repo

import androidx.datastore.core.DataStore
import com.simobr.bananabrain.core.data.di.AppScope
import com.simobr.bananabrain.core.data.store.StoredSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The first-launch gate (settings DataStore "onboarded") and whether onboarding is on screen.
 * Writes nothing else: the tutorial never touches Room (runs, stats, peels, records, Kiki, daily).
 */
@Singleton
class OnboardingRepository @Inject constructor(
    private val store: DataStore<StoredSettings>,
    @AppScope scope: CoroutineScope,
) {
    val onboarded: Flow<Boolean> = store.data.map { it.onboarded }.distinctUntilChanged()

    /** 01 / 02a / 02b screens alive right now (a replay from Settings included). */
    private val screens = MutableStateFlow(0)

    /**
     * True while onboarding runs: before the first launch is done (01 → 02b, and until the file is
     * read) or while a tutorial screen is up (Settings replay too). The ad gate (P12) reads it: no
     * app-open ad and no interstitial while it is true.
     */
    val onboardingActive: StateFlow<Boolean> = combine(onboarded, screens) { done, up -> !done || up > 0 }
        .stateIn(scope, SharingStarted.Eagerly, true)

    /** The tutorial finished, or Skip: later launches open Home. */
    suspend fun finish() {
        store.updateData { it.copy(onboarded = true) }
    }

    /** An onboarding screen's ViewModel was created ([shown]) or cleared. */
    fun screen(shown: Boolean) {
        screens.update { if (shown) it + 1 else (it - 1).coerceAtLeast(0) }
    }
}
