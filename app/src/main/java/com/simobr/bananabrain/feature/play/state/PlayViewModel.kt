package com.simobr.bananabrain.feature.play.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.bananabrain.BuildConfig
import com.simobr.bananabrain.core.ads.InterstitialCheck
import com.simobr.bananabrain.core.ads.RewardedAds
import com.simobr.bananabrain.core.ads.RewardedOffer
import com.simobr.bananabrain.core.ads.RewardedResult
import com.simobr.bananabrain.core.data.repo.RunInProgress
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.audio.MusicScene
import com.simobr.bananabrain.core.audio.PlaySounds
import com.simobr.bananabrain.core.audio.Sfx
import com.simobr.bananabrain.core.audio.Stings
import com.simobr.bananabrain.core.data.repo.DailyRecorder
import com.simobr.bananabrain.core.data.repo.LedgerRepository
import com.simobr.bananabrain.core.data.repo.RunRecorder
import com.simobr.bananabrain.core.data.repo.RunResultRepository
import com.simobr.bananabrain.core.data.repo.SettingsRepository
import com.simobr.bananabrain.core.data.repo.UnlocksRepository
import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.designsystem.theme.BananaMotion
import com.simobr.bananabrain.core.domain.economy.Purchase
import com.simobr.bananabrain.core.domain.economy.SpendOutcome
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.model.localDate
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Clock
import com.simobr.bananabrain.core.haptics.HapticKind as DeviceHaptic

/** Where the play screen goes next (11 and 12 are drawn by the play screen itself). */
sealed interface PlayExit {
    data object Home : PlayExit

    /** The Daily Bunch of [dateIso] is over: 15. */
    data class DailyResult(val dateIso: String) : PlayExit

    /** The Daily of [dateIso] was played already (or the app was killed mid-bunch and came back here): 23b, never a replay. */
    data class DailyDone(val dateIso: String) : PlayExit
}

/**
 * One run of Endless, Blitz or Reverse, or one Daily Bunch, driven by the P03 [RunReducer].
 * Daily: the date's row is written before the first board ([DailyRecorder.start]), each board
 * as it ends, one transaction each; a date with a row never plays again. Time enters only through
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
    private val recorder: RunRecorder,
    private val dailyRecorder: DailyRecorder,
    private val interstitial: InterstitialCheck,
    private val rewarded: RewardedAds,
    private val runInProgress: RunInProgress,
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
        PlayExtras(0, rules.economy, colourBlind = false, outfit = KikiOutfit.None, ad = RewardedOffer.NoAd, today = clock.localDate()),
    )

    /** A rewarded ad is opening / on screen ([AdUi.showing]); 23a snackbar after a failed one. */
    private data class AdUi(val showing: Boolean = false, val snackbar: Boolean = false)

    private val adUi = MutableStateFlow(AdUi())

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

    /** Set while a Second chance payment or the run end is in flight: a second tap does nothing. */
    private var busy = false

    /** The 11 / 12 sound timeline (sting, thud, fanfare, haptics); cancelled when the screen is left. */
    private var timeline: Job? = null

    /** Daily board writes, in play order; 15 opens only once every one of them is in. */
    private val dailyWrites = Mutex()

    init {
        start()
        viewModelScope.launch {
            combine(ledger.balance, settings.settings, unlocks.unlocks, rewarded.offer, adUi) { peels, s, u, ad, a ->
                PlayExtras(
                    peels,
                    rules.economy,
                    s.colourBlindAssist,
                    KikiOutfit.fromContentId(u.equippedOutfit),
                    ad,
                    clock.localDate(),
                    adShowing = a.showing,
                    adSnackbar = a.snackbar,
                )
            }.collect { e ->
                extras.value = e
                publish()
            }
        }
    }

    /** START: N = 4 (or the debug N), 3 lives; best and "Kiki beaten in this mode" read fresh. */
    private fun start() {
        if (args.mode == Mode.DAILY) return startDaily()
        viewModelScope.launch {
            val previousBest = runs.best(args.mode)
            val beaten = recorder.kikiBeaten(args.mode)
            val startN = args.startN?.coerceIn(1, rules.run.nMax) ?: rules.run.startN
            stealRevealSeed = null
            pendingNanos = 0L
            busy = false
            apply(reducer.start(args.mode, previousBest, beaten, startN), before = null)
            feedback.setMusicScene(MusicScene.BOARD)
        }
    }

    /**
     * The Daily of [PlayRoute.dateIso] (today when absent): its row first, then board 1. A date
     * with a row was played: 23b. So is a bunch killed mid-way and rebuilt here by the system.
     */
    private fun startDaily() {
        viewModelScope.launch {
            val dateIso = args.dateIso ?: clock.localDateIso()
            if (!dailyRecorder.start(dateIso)) {
                exits.trySend(PlayExit.DailyDone(dateIso))
                return@launch
            }
            val beaten = recorder.kikiBeaten(Mode.DAILY)
            pendingNanos = 0L
            apply(reducer.startDaily(dateIso, beaten), before = null)
            feedback.setMusicScene(MusicScene.BOARD)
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

    /** 23d "Leave": saves the run (unless nothing would be lost), interstitial check, then Home. */
    fun onLeave() = endRun(RunEvent.Leave(clock.localDateIso())) { exits.trySend(PlayExit.Home) }

    /**
     * The screen lost the foreground (ON_PAUSE: Home, recents, a call, split screen, screen off,
     * the Sharesheet): PAUSED, 23d on return (LOGIC "app resumed"). Not on 11 or 12: nothing runs
     * there (the reducer ignores it).
     */
    fun onAppPaused() {
        // A rewarded ad the player asked for covers the screen: not a pause (no 23d after it).
        if (adUi.value.showing) return
        dispatch(RunEvent.Pause)
    }

    // ---- 11 Game over --------------------------------------------------------------------------

    /** "3 peels": one ledger insert (−3 second_chance) in a transaction, then MEMORIZE at the same N. */
    fun onSecondChancePeels() {
        if (!canStartSecondChance()) return
        busy = true
        viewModelScope.launch {
            if (ledger.spend(Purchase.SecondChance) is SpendOutcome.Spent) secondChance()
            busy = false
        }
    }

    /**
     * "Watch ad" (explicit tap): only a reward that paid out (onUserEarnedReward) gives the Second
     * chance; closed early = nothing used; failed to show = 23a snackbar.
     */
    fun onSecondChanceWatchAd() {
        if (!canStartSecondChance() || extras.value.ad !is RewardedOffer.Ready) return
        busy = true
        viewModelScope.launch {
            if (watchAd(PLACEMENT_SECOND_CHANCE) == RewardedResult.EARNED) secondChance()
            busy = false
        }
    }

    /** One rewarded ad from a tap; 23d is not opened by the pause the ad causes. */
    private suspend fun watchAd(placement: String): RewardedResult {
        adUi.update { it.copy(showing = true, snackbar = false) }
        val result = rewarded.show(placement)
        adUi.update { AdUi(showing = false, snackbar = result == RewardedResult.NOT_SHOWN) }
        return result
    }

    /** 23a snackbar: OK, or its 4 s ran out. */
    fun onAdSnackbarDismiss() = adUi.update { it.copy(snackbar = false) }

    /** "Play again": save the run, interstitial check, then a new run (START). */
    fun onPlayAgain() = endRun(RunEvent.Finish(clock.localDateIso())) { start() }

    /** "Home" and Back on 11: save the run, interstitial check, then Home. */
    fun onGameOverHome() = endRun(RunEvent.Finish(clock.localDateIso())) { exits.trySend(PlayExit.Home) }

    private fun canStartSecondChance(): Boolean {
        val s = run.value ?: return false
        return !busy && s.phase == Phase.GAME_OVER && !s.secondChanceUsed
    }

    private fun secondChance() {
        stopTimeline()
        dispatch(RunEvent.SecondChance)
        feedback.setMusicScene(MusicScene.BOARD)
    }

    // ---- 12 Kiki drops his banana --------------------------------------------------------------

    /** "Keep going" and Back on 12: N = 10. */
    fun onKeepGoing() {
        if (run.value?.phase != Phase.KIKI_DROPS) return
        stopTimeline()
        dispatch(RunEvent.KeepGoing)
        // Daily: 12 followed board 5, so 15 comes next (it sets its own music).
        if (run.value?.phase != Phase.BUNCH_DONE) feedback.setMusicScene(MusicScene.BOARD)
    }

    /**
     * System Back (LOGIC Back table): closes 23d or the sheet; ignored during the 0.6 s / 1.2 s
     * moments; otherwise 23d, unless nothing would be lost (then straight Home).
     */
    fun onBack() {
        val s = run.value ?: return
        when {
            s.phase == Phase.GAME_OVER -> onGameOverHome() // LOGIC Back: 11 → save, Home
            s.phase == Phase.KIKI_DROPS -> onKeepGoing() // LOGIC Back: 12 = Keep going
            s.paused -> dispatch(RunEvent.Resume)
            s.stealSheetOpen -> dispatch(RunEvent.CloseSteal)
            s.phase == Phase.LEVEL_CLEAR || s.phase == Phase.FAIL_REVEAL || s.phase == Phase.BUNCH_DONE -> Unit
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

    /**
     * "Watch an ad" (explicit tap): the reveal only after onUserEarnedReward; closed early = the
     * sheet stays, nothing used; failed to show = 23a snackbar. The timer stays paused meanwhile.
     */
    fun onStealWatchAd() {
        if (run.value?.stealSheetOpen != true || adUi.value.showing || extras.value.ad !is RewardedOffer.Ready) return
        viewModelScope.launch {
            val earned = watchAd(PLACEMENT_STEAL) == RewardedResult.EARNED
            if (earned && run.value?.stealSheetOpen == true) dispatch(RunEvent.UseSteal)
        }
    }

    // ---- reducer -------------------------------------------------------------------------------

    private fun dispatch(event: RunEvent) {
        val s = run.value ?: return
        apply(reducer.reduce(s, event), before = s)
    }

    /**
     * The run's end, in one place: the reducer's RunEnded (RunResult, new_best, beat_kiki) is
     * written by [RunRecorder] in one transaction, then the interstitial check (11c / 23d), then
     * [then] (Home or a new run). A second tap finds the run ended and does nothing.
     */
    private fun endRun(event: RunEvent, then: () -> Unit) {
        val s = run.value ?: return
        if (busy) return
        val step = reducer.reduce(s, event)
        if (step.state == s) return
        busy = true
        stopTimeline()
        apply(step, before = s)
        val end = step.effects.filterIsInstance<RunEffect.RunEnded>().firstOrNull()?.end
        val check = step.effects.filterIsInstance<RunEffect.InterstitialCheck>().firstOrNull()
        viewModelScope.launch {
            if (end != null) recorder.record(end)
            if (check != null) interstitial.afterGameOver(check.mode)
            then()
        }
    }

    private fun apply(step: RunStep, before: RunState?) {
        run.value = step.state
        // 23f: no app-open ad while a run is under way (until it is saved).
        runInProgress.set(this, !step.state.ended)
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
                if (BuildConfig.DEBUG) {
                    val daily = after.daily
                    if (daily != null) {
                        Log.d(TAG, "daily ${daily.dateIso} board ${daily.index + 1} n=${after.n} slots=${after.board.map { it.slot }}")
                    } else {
                        Log.d(TAG, "board ${after.mode} n=${after.n} seed=${e.seed}")
                    }
                }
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
                // +5 now, in its own transaction; not cancelled if the screen goes away meanwhile.
                viewModelScope.launch { withContext(NonCancellable) { recorder.recordKikiWin(e.mode) } }
                kikiDropsTimeline()
            }
            RunEffect.GameOver -> gameOverTimeline(after.isNewBest)
            // Written by endRun(), with the interstitial check that follows them.
            is RunEffect.RunEnded, is RunEffect.InterstitialCheck -> Unit
            // One transaction per board, in order; not cancelled if the screen goes away meanwhile.
            is RunEffect.DailyBoardPlayed -> viewModelScope.launch {
                withContext(NonCancellable) { dailyWrites.withLock { dailyRecorder.saveBoard(e.dateIso, e.board) } }
            }
            is RunEffect.BunchDone -> viewModelScope.launch {
                dailyWrites.withLock { } // every board saved first: 15 reads them
                exits.trySend(PlayExit.DailyResult(e.dateIso))
            }
            // Its boards are saved as they end; endRun() goes Home.
            is RunEffect.DailyLeft -> Unit
        }
    }

    /**
     * 11 caption: heavy on entry (the reducer's haptic, same step) · sfx_game_over + sfx_kiki_laugh,
     * or sfx_new_best + sfx_kiki_clap and a double tick when the badge pops after the count-up.
     * Music: full (non-play screen), off while the sting plays, then back where it stopped.
     */
    private fun gameOverTimeline(newBest: Boolean) {
        val sting = if (newBest) Sfx.NEW_BEST else Sfx.GAME_OVER
        feedback.setMusicScene(MusicScene.MENU)
        feedback.setStingPlaying(true)
        feedback.event(sound = sting)
        feedback.event(sound = if (newBest) Sfx.KIKI_CLAP else Sfx.KIKI_LAUGH)
        timeline = viewModelScope.launch {
            launch {
                delay(Stings.lengthMs(sting))
                feedback.setStingPlaying(false)
            }
            if (newBest) {
                delay(BananaMotion.SCORE_COUNT_UP_MS.toLong())
                feedback.event(haptic = DeviceHaptic.DOUBLE_TICK)
            }
        }
    }

    /**
     * 12 caption + SOUND.md: heavy at the drop (the reducer's haptic) with sfx_kiki_shock on the
     * first frame; music stops; double tick on the "10" slam; sfx_banana_thud when the banana
     * lands; sting_fanfare after the thud; music back after the fanfare. Times are from 12's
     * appearance after the 150 ms freeze + 80 ms flash.
     */
    private fun kikiDropsTimeline() {
        feedback.setMusicScene(MusicScene.MENU)
        feedback.setStingPlaying(true)
        feedback.event(sound = Sfx.KIKI_SHOCK)
        val shown = (BananaMotion.KIKI_DROPS_FREEZE_MS + BananaMotion.KIKI_DROPS_FLASH_MS).toLong()
        timeline = viewModelScope.launch {
            launch {
                delay(shown + BananaMotion.SLAM_AT_MS)
                feedback.event(haptic = DeviceHaptic.DOUBLE_TICK)
            }
            delay(shown + BananaMotion.BANANA_FALL_MS)
            feedback.event(sound = Sfx.BANANA_THUD)
            delay(Stings.BANANA_THUD_MS)
            feedback.event(sound = Sfx.STING_FANFARE)
            delay(Stings.FANFARE_MS)
            feedback.setStingPlaying(false)
        }
    }

    private fun stopTimeline() {
        timeline?.cancel()
        timeline = null
        feedback.setStingPlaying(false)
    }

    override fun onCleared() {
        feedback.setStingPlaying(false)
        runInProgress.set(this, false)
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

        /** Placement names for the debug "Ads" log. */
        private const val PLACEMENT_STEAL = "steal"
        private const val PLACEMENT_SECOND_CHANCE = "second chance"
    }
}
