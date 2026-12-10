package com.simobr.bananabrain.feature.play.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.bananabrain.BuildConfig
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.audio.PlaySounds
import com.simobr.bananabrain.core.audio.Sfx
import com.simobr.bananabrain.core.data.repo.LedgerRepository
import com.simobr.bananabrain.core.data.repo.RunResultRepository
import com.simobr.bananabrain.core.data.repo.SettingsRepository
import com.simobr.bananabrain.core.data.repo.UnlocksRepository
import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.domain.economy.LedgerReason
import com.simobr.bananabrain.core.domain.economy.Purchase
import com.simobr.bananabrain.core.domain.economy.SpendOutcome
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.model.localDateIso
import com.simobr.bananabrain.core.domain.rng.SplitMix64
import com.simobr.bananabrain.core.domain.rules.GameRules
import com.simobr.bananabrain.core.domain.run.HapticKind
import com.simobr.bananabrain.core.domain.run.Phase
import com.simobr.bananabrain.core.domain.run.RunEffect
import com.simobr.bananabrain.core.domain.run.RunEvent
import com.simobr.bananabrain.core.domain.run.RunReducer
import com.simobr.bananabrain.core.domain.run.RunState
import com.simobr.bananabrain.core.domain.run.RunStep
import com.simobr.bananabrain.core.domain.run.SeedSource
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
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import com.simobr.bananabrain.core.haptics.HapticKind as DeviceHaptic

/** Where the play screen goes next. */
sealed interface PlayExit {
    data object Home : PlayExit
    data class GameOver(val mode: Mode) : PlayExit
    data class KikiDrops(val mode: Mode) : PlayExit
}

/**
 * One run of Endless, Blitz or Reverse, driven by the P03 [RunReducer]. Time enters only through
 * [onFrame] (frame time from the screen, never wall-clock). Every effect of a reducer step is
 * turned into its sound + haptic here, in one place, from that same step.
 */
@HiltViewModel(assistedFactory = PlayViewModel.Factory::class)
class PlayViewModel @AssistedInject constructor(
    @Assisted private val args: PlayRoute,
    private val rules: GameRules,
    private val runs: RunResultRepository,
    private val ledger: LedgerRepository,
    private val settings: SettingsRepository,
    private val unlocks: UnlocksRepository,
    private val feedback: Feedback,
    private val clock: Clock,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(args: PlayRoute): PlayViewModel
    }

    /** Endless / Blitz / Reverse: a fresh seed per board from System.nanoTime(); the debug route pins one. */
    private val seeds: SeedSource = args.seed?.let { pinned ->
        val chain = SplitMix64(pinned)
        var first = true
        SeedSource { if (first) pinned.also { first = false } else chain.next() }
    } ?: SeedSource { System.nanoTime() }

    private val reducer = RunReducer(rules.run, seeds)

    private val run = MutableStateFlow<RunState?>(null)
    private val extras = MutableStateFlow(
        PlayExtras(0, rules.economy.stealCost, colourBlind = false, outfit = KikiOutfit.None, ad = AdOfferUi.Unavailable),
    )

    private val _ui = MutableStateFlow<PlayUiState?>(null)

    /** Everything but the running timer: equal states are not re-emitted, so the board only recomposes on real changes. */
    val ui: StateFlow<PlayUiState?> = _ui.asStateFlow()

    private val _timer = MutableStateFlow(TimerSnapshot.Empty)

    /** Kiki's banana, for the timer bar's draw phase only. */
    val timer: StateFlow<TimerSnapshot> = _timer.asStateFlow()

    private val exits = Channel<PlayExit>(Channel.BUFFERED)
    val exit: Flow<PlayExit> = exits.receiveAsFlow()

    /** Frame time not yet handed to the reducer (below 1 ms). */
    private var pendingNanos = 0L

    init {
        viewModelScope.launch {
            val previousBest = runs.best(args.mode)
            val beaten = ledger.all().any { it.reason == LedgerReason.beatKiki(args.mode) }
            val startN = args.startN?.coerceIn(1, rules.run.nMax) ?: rules.run.startN
            apply(reducer.start(args.mode, previousBest, beaten, startN), before = null)
        }
        viewModelScope.launch {
            combine(ledger.balance, settings.settings, unlocks.unlocks) { peels, s, u ->
                PlayExtras(peels, rules.economy.stealCost, s.colourBlindAssist, kikiOutfit(u.equippedOutfit), AdOfferUi.Unavailable)
            }.collect { e ->
                extras.value = e
                publish()
            }
        }
    }

    // ---- input ---------------------------------------------------------------------------------

    /** One display frame went by: [deltaNanos] of monotonic frame time. */
    fun onFrame(deltaNanos: Long) {
        val s = run.value ?: return
        if (deltaNanos <= 0L) return
        pendingNanos += deltaNanos
        val ms = pendingNanos / NANOS_PER_MS
        if (ms == 0L) return
        pendingNanos -= ms * NANOS_PER_MS
        dispatch(RunEvent.Tick(ms))
        val after = run.value ?: return
        if (s.phase == Phase.RECALL && after.phase == Phase.RECALL &&
            PlaySounds.munchCrossed(after.timerTotalMs, s.timerLeftMs, after.timerLeftMs)
        ) {
            feedback.event(sound = Sfx.MUNCH)
        }
    }

    /** True while the run needs frames (any unpaused, unfinished phase). */
    fun needsFrames(s: PlayUiState?): Boolean =
        s != null && s.leave == null && s.phase in TIMED

    fun onTileDown(number: Int) = dispatch(RunEvent.TapTile(number))

    fun onPause() = dispatch(RunEvent.Pause)

    /** 23d "Keep playing" or Back on the dialog. */
    fun onKeepPlaying() = dispatch(RunEvent.Resume)

    /** 23d "Leave": saves the run (unless nothing would be lost), then Home. */
    fun onLeave() {
        dispatch(RunEvent.Leave(clock.localDateIso()))
        exits.trySend(PlayExit.Home)
    }

    /**
     * The screen lost the foreground (ON_PAUSE: Home, recents, a call, split screen, screen off):
     * PAUSED, 23d on return (LOGIC "app resumed"). Not while 12 is on top: nothing runs then.
     */
    fun onAppPaused() {
        val s = run.value ?: return
        if (s.phase != Phase.KIKI_DROPS) dispatch(RunEvent.Pause)
    }

    /** Screen 12 "Keep going" brought the player back. */
    fun onBackFromKikiDrops() {
        if (run.value?.phase == Phase.KIKI_DROPS) dispatch(RunEvent.KeepGoing)
    }

    /**
     * System Back (LOGIC Back table): closes 23d or the sheet; ignored during the 0.6 s / 1.2 s
     * moments; otherwise 23d, unless nothing would be lost (then straight Home).
     */
    fun onBack() {
        val s = run.value ?: return
        when {
            s.paused -> dispatch(RunEvent.Resume)
            s.stealSheetOpen -> dispatch(RunEvent.CloseSteal)
            s.phase == Phase.LEVEL_CLEAR || s.phase == Phase.FAIL_REVEAL -> Unit
            reducer.nothingToLose(s) -> onLeave()
            else -> dispatch(RunEvent.Pause)
        }
    }

    fun onStealBar() = dispatch(RunEvent.OpenSteal)

    fun onStealDismiss() = dispatch(RunEvent.CloseSteal)

    /** "Use 2 peels": one ledger insert (−2 steal) in a transaction, then the reveal. */
    fun onStealUsePeels() {
        viewModelScope.launch {
            if (run.value?.stealSheetOpen != true) return@launch
            if (ledger.spend(Purchase.Steal) is SpendOutcome.Spent) dispatch(RunEvent.UseSteal)
        }
    }

    /** "Watch an ad": rewarded ads come in P12 (only after this explicit tap). */
    fun onStealWatchAd() = Unit

    // ---- reducer -------------------------------------------------------------------------------

    private fun dispatch(event: RunEvent) {
        val s = run.value ?: return
        apply(reducer.reduce(s, event), before = s)
    }

    private fun apply(step: RunStep, before: RunState?) {
        run.value = step.state
        // Before publishing, so the reveal's first frame already fades in.
        if (RunEffect.StealRevealed in step.effects) stealRevealSeed = step.state.seed
        publish()
        step.effects.forEach { effect(it, before, step.state) }
    }

    /** Seed of the layout the steal reveal ran on: its tiles fade (10), a new layout's do not. */
    private var stealRevealSeed: Long? = null

    private fun publish() {
        val s = run.value ?: return
        _ui.update { s.toPlayUi(rules.run, extras.value, stealRevealedHere = stealRevealSeed == s.seed) }
        _timer.value = TimerSnapshot(s.timerLeftMs, s.timerTotalMs, rules.run.pinkBelowFraction)
    }

    /** Effect → sound + haptic (docs/SOUND.md, LOGIC Haptics), ledger and navigation. */
    private fun effect(e: RunEffect, before: RunState?, after: RunState) {
        when (e) {
            is RunEffect.BoardDealt -> {
                if (BuildConfig.DEBUG) Log.d(TAG, "board ${after.mode} n=${after.n} seed=${e.seed}")
                feedback.event(sound = Sfx.DEAL)
            }
            is RunEffect.Peeled -> feedback.event(
                sound = Sfx.PEEL,
                rate = PlaySounds.peelRate(before?.peeled?.size ?: 0),
            )
            RunEffect.TimerStarted ->
                // Blitz: the 0.6 s flash ended and every tile hid (its tick is the Haptic effect).
                if (after.mode == Mode.BLITZ && after.peeled.isEmpty()) feedback.event(sound = Sfx.BLITZ_HIDE)
            is RunEffect.Haptic -> feedback.event(haptic = e.kind.toDevice())
            is RunEffect.Splat -> {
                feedback.event(sound = Sfx.BONK)
                feedback.event(sound = Sfx.SPLAT)
                laughSoon()
            }
            RunEffect.TimeUp -> laughSoon()
            RunEffect.LifeLost, RunEffect.KikiLaughs -> Unit // drawn from the state
            is RunEffect.LevelCleared -> feedback.event(sound = Sfx.CLEAR)
            RunEffect.StealRevealed -> feedback.event(sound = Sfx.STEAL)
            is RunEffect.KikiDrops -> {
                viewModelScope.launch { ledger.earnBeatKikiOnce(e.mode) }
                exits.trySend(PlayExit.KikiDrops(e.mode))
            }
            RunEffect.GameOver -> {
                val best = after.score > after.previousBest
                feedback.event(sound = if (best) Sfx.NEW_BEST else Sfx.GAME_OVER)
                exits.trySend(PlayExit.GameOver(after.mode))
            }
            is RunEffect.SaveRun -> viewModelScope.launch { runs.save(e.result) }
            is RunEffect.NewBest -> viewModelScope.launch { ledger.earnNewBest() }
            is RunEffect.InterstitialCheck -> Unit // ad pacing arrives with the ads (P12)
        }
    }

    /** 09: sfx_kiki_laugh 300 ms after the splat (or the timeout). */
    private fun laughSoon() {
        viewModelScope.launch {
            delay(LAUGH_DELAY_MS)
            feedback.event(sound = Sfx.KIKI_LAUGH)
        }
    }

    private fun HapticKind.toDevice(): DeviceHaptic = when (this) {
        HapticKind.TICK -> DeviceHaptic.TICK
        HapticKind.DOUBLE_TICK -> DeviceHaptic.DOUBLE_TICK
        HapticKind.HEAVY -> DeviceHaptic.HEAVY
    }

    companion object {
        private const val TAG = "BananaBrain"
        private const val NANOS_PER_MS = 1_000_000L

        /** 09 caption: "sfx_splat + sfx_kiki_laugh (300 ms delay)". */
        const val LAUGH_DELAY_MS = 300L

        private val TIMED = setOf(Phase.MEMORIZE, Phase.RECALL, Phase.LEVEL_CLEAR, Phase.FAIL_REVEAL)

        /** Content outfit id ("party_hat") → Kiki look; "default" and unknown ids → no outfit. */
        fun kikiOutfit(id: String?): KikiOutfit {
            val name = id?.split('_')?.joinToString("") { part -> part.replaceFirstChar { it.uppercase() } }
            return KikiOutfit.entries.firstOrNull { it.name == name } ?: KikiOutfit.None
        }
    }
}
