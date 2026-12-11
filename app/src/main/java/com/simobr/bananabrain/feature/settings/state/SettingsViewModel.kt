package com.simobr.bananabrain.feature.settings.state

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.bananabrain.core.ads.AdGate
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.data.repo.DailyStateRepository
import com.simobr.bananabrain.core.data.repo.LedgerRepository
import com.simobr.bananabrain.core.data.repo.ProgressReset
import com.simobr.bananabrain.core.data.repo.SettingsRepository
import com.simobr.bananabrain.core.domain.daily.DailyRules
import com.simobr.bananabrain.core.domain.model.Settings
import com.simobr.bananabrain.core.domain.model.localDate
import com.simobr.bananabrain.core.haptics.HapticKind
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject

/** One Settings switch. */
enum class Toggle { SOUND, MUSIC, HAPTICS, COLOUR_BLIND }

/**
 * 20a / 20b. [privacyOptions]: UMP says privacy options are required (else the row is hidden);
 * [balance] and [streak] fill 20b's "Your scores, 23 peels, … your 12-day streak …";
 * [resetDone] shows "Progress reset." after a reset.
 */
@Immutable
data class SettingsUiState(
    val settings: Settings,
    val privacyOptions: Boolean,
    val balance: Int,
    val streak: Int,
    val resetDone: Boolean,
)

/**
 * 20a: every switch writes Settings (DataStore) and applies at once (sound / music / haptics gates
 * read the same store; colour-blind assist is read by the board). Toggle = tick; the haptics
 * switch writes first, so turning haptics off gives no tick (20a caption).
 * 20b: Reset = heavy, then the P04 [ProgressReset] (keeps settings, consent, ad pacing).
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepo: SettingsRepository,
    ledger: LedgerRepository,
    daily: DailyStateRepository,
    private val ads: AdGate,
    private val progress: ProgressReset,
    private val feedback: Feedback,
    clock: Clock,
) : ViewModel() {

    private val resetDone = MutableStateFlow(false)

    val ui: StateFlow<SettingsUiState?> = combine(
        settingsRepo.settings,
        ads.privacyOptionsRequired,
        ledger.balance,
        daily.all,
        resetDone,
    ) { s, privacy, balance, d, done ->
        SettingsUiState(
            settings = s,
            privacyOptions = privacy,
            balance = balance,
            streak = DailyRules.currentStreak(DailyRules.playedDates(d), clock.localDate()),
            resetDone = done,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun onToggle(toggle: Toggle, on: Boolean) {
        viewModelScope.launch {
            if (toggle != Toggle.HAPTICS) feedback.event(haptic = HapticKind.TICK)
            settingsRepo.update {
                when (toggle) {
                    Toggle.SOUND -> it.copy(sound = on)
                    Toggle.MUSIC -> it.copy(music = on)
                    Toggle.HAPTICS -> it.copy(haptics = on)
                    Toggle.COLOUR_BLIND -> it.copy(colourBlindAssist = on)
                }
            }
            // The haptics gate (Settings.current) sees the value just written: on → tick, off → nothing.
            if (toggle == Toggle.HAPTICS) {
                settingsRepo.current.first { it.haptics == on }
                feedback.event(haptic = HapticKind.TICK)
            }
        }
    }

    /** A row that opens something (tutorial, privacy options, About, Reset). */
    fun onRow() = feedback.uiTap()

    fun onPrivacyOptions() {
        feedback.uiTap()
        ads.showPrivacyOptions()
    }

    /** 20b "Reset": heavy, everything but settings / consent / ad pacing goes, then the snackbar. */
    fun onReset(done: () -> Unit) {
        feedback.event(haptic = HapticKind.HEAVY)
        viewModelScope.launch {
            progress.reset()
            resetDone.value = true
            done()
        }
    }

    fun onSnackbarGone() {
        resetDone.value = false
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
