package com.simobr.bananabrain.feature.play

import android.app.Application
import android.os.Looper
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.bananabrain.core.ads.InterstitialCheck
import com.simobr.bananabrain.core.ads.RewardedAds
import com.simobr.bananabrain.core.ads.AdFormat
import com.simobr.bananabrain.core.ads.AdGate
import com.simobr.bananabrain.core.ads.RewardedResult
import com.simobr.bananabrain.core.ads.AdLog
import com.simobr.bananabrain.core.ads.FakeAdSdk
import com.simobr.bananabrain.core.data.repo.RunInProgress
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.audio.MusicScene
import com.simobr.bananabrain.core.audio.Sfx
import com.simobr.bananabrain.core.data.DataTestEnv
import com.simobr.bananabrain.core.data.MutableClock
import com.simobr.bananabrain.core.designsystem.component.PowerUpState
import com.simobr.bananabrain.core.designsystem.component.TileState
import com.simobr.bananabrain.core.designsystem.component.TileTransition
import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.domain.Logic
import com.simobr.bananabrain.core.domain.economy.Purchase
import com.simobr.bananabrain.core.domain.board.Boards
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.model.RunResult
import com.simobr.bananabrain.core.domain.run.RunEnd
import com.simobr.bananabrain.core.domain.run.Phase
import com.simobr.bananabrain.core.haptics.HapticKind
import com.simobr.bananabrain.core.ads.RewardedOffer
import com.simobr.bananabrain.feature.play.state.DailyHeaderUi
import com.simobr.bananabrain.feature.play.state.KikiDropsUi
import com.simobr.bananabrain.feature.play.state.PlayExit
import com.simobr.bananabrain.feature.play.state.SecondChanceUi
import com.simobr.bananabrain.feature.play.state.PlayRoute
import com.simobr.bananabrain.feature.play.state.PlayUiState
import com.simobr.bananabrain.feature.play.state.PlayViewModel
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class PlayViewModelTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val env by lazy {
        DataTestEnv(tmp.root, MutableClock.at(ZonedDateTime.of(2026, 12, 10, 10, 0, 0, 0, ZoneId.of("Africa/Casablanca"))))
    }

    /** What the screen asked of the speakers and the vibrator, in order. */
    data class Event(val sound: Sfx?, val haptic: HapticKind?, val rate: Float)

    private val events = mutableListOf<Event>()
    private val scenes = mutableListOf<MusicScene>()
    private val stings = mutableListOf<Boolean>()
    private val feedback = object : Feedback {
        override fun uiTap() = Unit
        override fun setMusicScene(scene: MusicScene) {
            scenes += scene
        }
        override fun setStingPlaying(playing: Boolean) {
            stings += playing
        }
        override fun event(sound: Sfx?, haptic: HapticKind?, rate: Float) {
            events += Event(sound, haptic, rate)
        }
    }

    private val exits = mutableListOf<PlayExit>()
    private val scope = MainScope()

    /** No consent, nothing loaded: every rewarded button is "No ad right now" unless a test says otherwise. */
    private val ads = FakeAdSdk()
    private val gate by lazy { AdGate(env.pacing, env.clock) }
    private val noLog = AdLog { }
    private val runInProgress = RunInProgress()

    @After
    fun tearDown() {
        scope.cancel()
        env.close()
    }

    private fun vm(mode: Mode = Mode.ENDLESS, n: Int = 4, seed: Long = 42L, route: PlayRoute? = null): PlayViewModel {
        val vm = PlayViewModel(
            route ?: PlayRoute(mode, startN = n, seed = seed),
            Logic.rules, env.runs, env.ledger, env.settings, env.unlocks, feedback, env.clock,
            env.recorder,
            env.dailyRecorder,
            InterstitialCheck(env.adState, env.pacing, gate, ads, env.onboarding, noLog),
            RewardedAds(env.adState, env.pacing, gate, ads, env.onboarding, noLog),
            runInProgress,
        )
        awaitUi(vm) { true }
        scope.launch { vm.exit.collect { exits += it } }
        idle()
        return vm
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    /** P09: every Kiki on the play screens (HUD, sheets, 11, 12) and the 13a share card wears the equipped outfit. */
    @Test
    fun outfit_isTheEquippedOne_forKikiAndThe13aShareCard() {
        runBlocking {
            env.fund(8)
            env.ledger.spend(Purchase.Outfit("crown"))
            env.unlocks.equip("crown")
        }
        // The first state uses no outfit until Unlocks is read; then the equipped one.
        assertEquals(KikiOutfit.Crown, awaitUi(vm()) { it.outfit == KikiOutfit.Crown }.outfit)
    }

    private fun awaitUi(vm: PlayViewModel, cond: (PlayUiState) -> Boolean): PlayUiState {
        val end = System.currentTimeMillis() + 5_000
        while (System.currentTimeMillis() < end) {
            idle()
            val s = vm.ui.value
            if (s != null && cond(s)) return s
            Thread.sleep(5)
        }
        throw AssertionError("ui never met the condition; last = ${vm.ui.value}")
    }

    private fun ui(vm: PlayViewModel) = vm.ui.value!!

    /** [ms] of frame time in 60 Hz frames (16.666… ms, kept in nanoseconds). */
    private fun frames(vm: PlayViewModel, ms: Long) {
        val frame = 16_666_667L
        var left = ms * 1_000_000L
        while (left > 0) {
            val d = minOf(frame, left)
            vm.onFrame(d)
            left -= d
        }
        idle()
    }

    private fun tapInOrder(vm: PlayViewModel, numbers: Iterable<Int>) = numbers.forEach { vm.onTileDown(it) }

    // ---- start, seeds --------------------------------------------------------------------------

    @Test
    fun debugRoute_anyModeAnyN_fixedSeed_dealsThatBoard() {
        val vm = vm(Mode.REVERSE, n = 7, seed = 42L)
        val ui = ui(vm)
        assertNull(ui.dailyHeader) // runs keep "Level N"
        assertEquals(7, ui.n)
        assertEquals(Boards.seeded(42L, 7), ui.tiles.map { it.tile })
        assertEquals(Sfx.DEAL, events.first().sound)
    }

    // ---- Back table inside a run ---------------------------------------------------------------

    @Test
    fun back_freshRunNothingToLose_leavesStraightHome_savesNothing() {
        val vm = vm()
        vm.onBack()
        idle()
        assertEquals(listOf(PlayExit.Home), exits)
        assertEquals(0, runBlocking { env.runs.best(Mode.ENDLESS) })
    }

    @Test
    fun back_inRecall_opens23d_backAgainResumes() {
        val vm = vm()
        vm.onTileDown(1)
        vm.onBack()
        assertNotNull(ui(vm).leave)
        vm.onBack()
        assertNull(ui(vm).leave)
        assertTrue(exits.isEmpty())
    }

    @Test
    fun back_ignoredDuringLevelClearAndFailReveal() {
        val vm = vm()
        tapInOrder(vm, 1..4)
        assertEquals(Phase.LEVEL_CLEAR, ui(vm).phase)
        vm.onBack()
        assertNull(ui(vm).leave)
        frames(vm, 600)
        vm.onTileDown(1)
        vm.onTileDown(5) // wrong
        assertEquals(Phase.FAIL_REVEAL, ui(vm).phase)
        vm.onBack()
        assertNull(ui(vm).leave)
    }

    @Test
    fun back_onTheStealSheet_closesIt() {
        val vm = vm()
        runBlocking { env.fund(2) } // 2 peels
        awaitUi(vm) { true }
        vm.onTileDown(1)
        awaitUi(vm) { it.stealBar == PowerUpState.Available }
        vm.onStealBar()
        assertNotNull(ui(vm).stealSheet)
        vm.onBack()
        assertNull(ui(vm).stealSheet)
        assertNull(ui(vm).leave)
    }

    @Test
    fun leave_from23d_savesTheRun_thenHome() {
        val vm = vm()
        tapInOrder(vm, 1..4)
        frames(vm, 600) // level clear → N = 5
        vm.onTileDown(1)
        vm.onPause()
        vm.onLeave()
        awaitExit() // after the run is saved
        val best = runBlocking { withTimeout(5_000) { env.runs.observeBest(Mode.ENDLESS).first { it > 0 } } }
        assertEquals(4, best)
    }

    // ---- app resumed → PAUSED ------------------------------------------------------------------

    @Test
    fun onAppPaused_pausesTheRun_andFramesStopCounting() {
        val vm = vm()
        vm.onTileDown(1)
        vm.onAppPaused()
        val paused = ui(vm)
        assertNotNull(paused.leave)
        assertFalse(vm.needsFrames(paused))
        val before = vm.timer.value.leftMs
        vm.onFrame(500_000_000L)
        assertEquals(before, vm.timer.value.leftMs)
    }

    // ---- frame time ------------------------------------------------------------------------------

    @Test
    fun frames_subMillisecondNanosCarryOver_noDrift() {
        val vm = vm()
        vm.onTileDown(1)
        val total = vm.timer.value.totalMs
        repeat(300) { vm.onFrame(16_666_667L) } // 5 s of 60 Hz frames (N = 4 allows 6.8 s)
        // 300 × 16.666667 ms = 5 000.0001 ms: whole milliseconds, no per-frame rounding loss.
        assertEquals(total - 5_000L, vm.timer.value.leftMs)
    }

    // ---- sounds + haptics, one event each --------------------------------------------------------

    @Test
    fun peel_rate0_9plus0_04k_withItsTick() {
        val vm = vm()
        events.clear()
        tapInOrder(vm, 1..3)
        val peels = events.filter { it.sound == Sfx.PEEL }
        listOf(0.9f, 0.94f, 0.98f).zip(peels.map { it.rate }).forEach { (want, got) -> assertEquals(want, got, 1e-5f) }
        assertEquals(3, peels.size)
        assertEquals(3, events.count { it.haptic == HapticKind.TICK })
    }

    @Test
    fun munch_everyQuarterEaten_andTheLast3sTicks() {
        val vm = vm() // N = 4: 6.8 s
        vm.onTileDown(1)
        events.clear()
        frames(vm, 6_000)
        assertEquals(3, events.count { it.sound == Sfx.MUNCH }) // 25, 50, 75 %
        assertEquals(3, events.count { it.haptic == HapticKind.TICK }) // 3 s, 2 s, 1 s
    }

    @Test
    fun wrongTap_bonkSplatHeavy_thenKikiLaughs300msLater() {
        val vm = vm()
        vm.onTileDown(1)
        events.clear()
        vm.onTileDown(4)
        assertEquals(listOf(Sfx.BONK, Sfx.SPLAT), events.mapNotNull { it.sound })
        assertTrue(events.any { it.haptic == HapticKind.HEAVY })
        assertFalse(events.any { it.sound == Sfx.KIKI_LAUGH })
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(PlayViewModel.LAUGH_DELAY_MS))
        assertTrue(events.any { it.sound == Sfx.KIKI_LAUGH })
    }

    @Test
    fun steal_usePeels_spends2_revealsAndPlaysStealWithDoubleTick() {
        val vm = vm()
        runBlocking { env.fund(3) }
        vm.onTileDown(1)
        awaitUi(vm) { it.stealBar == PowerUpState.Available }
        vm.onStealBar()
        events.clear()
        vm.onStealUsePeels()
        val after = awaitUi(vm) { it.stealSheet == null }
        assertEquals(PowerUpState.Used, after.stealBar)
        assertTrue(events.contains(Event(Sfx.STEAL, null, 1f)))
        assertTrue(events.any { it.haptic == HapticKind.DOUBLE_TICK })
        assertEquals(1, runBlocking { env.ledger.balance.first() })
        assertTrue(runBlocking { env.ledger.all() }.any { it.reason == "steal" && it.amount == -2 })
    }

    @Test
    fun stealReveal_fadesOnItsLayout_thenANewLayoutDoesNot() {
        val vm = vm(Mode.BLITZ)
        runBlocking { env.fund(3) }
        frames(vm, 700) // Blitz: 0.6 s flash, then recall
        assertEquals(TileTransition.Flip, ui(vm).tileTransition)
        awaitUi(vm) { it.stealBar == PowerUpState.Available }
        vm.onStealBar()
        vm.onStealUsePeels()
        val revealing = awaitUi(vm) { it.stealSheet == null && it.tiles.any { t -> t.state == TileState.Showing } }
        assertEquals(TileTransition.Fade, revealing.tileTransition)
        frames(vm, 900) // the 0.8 s reveal ends (taps are ignored while it runs)
        vm.onTileDown(4) // wrong (expects 1): new layout, same N
        frames(vm, 1_300)
        assertEquals(Phase.MEMORIZE, ui(vm).phase)
        assertEquals(TileTransition.Flip, ui(vm).tileTransition)
    }

    // ---- P12 rewarded ads (10 Steal, 11a Second chance) -----------------------------------------

    /** Onboarded, consent given, a rewarded ad loaded. */
    private fun adsReady() = runBlocking {
        env.onboarding.finish()
        val end = System.currentTimeMillis() + 5_000
        while (env.onboarding.onboardingActive.value && System.currentTimeMillis() < end) Thread.sleep(5)
        ads.canRequestAds.value = true
        ads.loaded.value = setOf(AdFormat.REWARDED)
    }

    private fun openStealWithAd(vm: PlayViewModel) {
        vm.onTileDown(1)
        awaitUi(vm) { it.stealBar == PowerUpState.Available }
        vm.onStealBar()
        awaitUi(vm) { it.stealSheet?.ad is RewardedOffer.Ready }
    }

    @Test
    fun stealAd_earned_reveals_noPeelsSpent() {
        adsReady()
        val vm = vm()
        openStealWithAd(vm)
        vm.onStealWatchAd()
        val after = awaitUi(vm) { it.stealSheet == null }
        assertEquals(PowerUpState.Used, after.stealBar)
        assertEquals(0, runBlocking { env.ledger.balance.first() })
        assertEquals(listOf(AdFormat.REWARDED), ads.shown)
    }

    @Test
    fun stealAd_closedEarly_sheetStays_powerUpNotUsed() {
        adsReady()
        val vm = vm()
        openStealWithAd(vm)
        ads.nextRewarded = RewardedResult.CLOSED_EARLY
        vm.onStealWatchAd()
        val after = awaitUi(vm) { !it.adShowing && it.stealSheet?.ad is RewardedOffer.Cooldown }
        assertTrue(after.stealSheet != null)
        assertFalse(after.adSnackbar)
        assertEquals(Phase.RECALL, after.phase)
    }

    @Test
    fun stealAd_failedToShow_23aSnackbar_untilDismissed() {
        adsReady()
        val vm = vm()
        openStealWithAd(vm)
        ads.nextRewarded = RewardedResult.NOT_SHOWN
        vm.onStealWatchAd()
        assertTrue(awaitUi(vm) { it.adSnackbar }.stealSheet != null)
        vm.onAdSnackbarDismiss()
        awaitUi(vm) { !it.adSnackbar }
    }

    @Test
    fun stealAd_onScreen_appPauseIsNot23d() {
        adsReady()
        val vm = vm()
        openStealWithAd(vm)
        val hold = kotlinx.coroutines.CompletableDeferred<Unit>()
        ads.holdRewarded = hold
        vm.onStealWatchAd()
        awaitUi(vm) { it.adShowing }
        vm.onAppPaused() // the ad activity covers the screen
        hold.complete(Unit)
        val after = awaitUi(vm) { it.stealSheet == null }
        assertEquals(null, after.leave)
    }

    @Test
    fun secondChanceAd_earned_continuesWithOneLife_closedEarly_staysOnGameOver() {
        adsReady()
        val vm = vm()
        loseAllLives(vm)
        awaitUi(vm) { (it.gameOver?.secondChance as? SecondChanceUi.Offer)?.ad is RewardedOffer.Ready }
        ads.nextRewarded = RewardedResult.CLOSED_EARLY
        vm.onSecondChanceWatchAd()
        awaitUi(vm) { (it.gameOver?.secondChance as? SecondChanceUi.Offer)?.ad is RewardedOffer.Cooldown }
        assertEquals(Phase.GAME_OVER, ui(vm).phase)
        env.clock.advanceMs(3 * 60_000L)
        ads.loaded.value = setOf(AdFormat.REWARDED)
        ads.nextRewarded = RewardedResult.EARNED
        // The offer re-reads the clock when AdState or "loaded" change.
        awaitUi(vm) { (it.gameOver?.secondChance as? SecondChanceUi.Offer)?.ad is RewardedOffer.Ready }
        vm.onSecondChanceWatchAd()
        val back = awaitUi(vm) { it.phase == Phase.MEMORIZE }
        assertEquals(1, back.lives)
    }

    @Test
    fun runInProgress_fromTheFirstBoard_untilTheRunIsSaved() {
        val vm = vm()
        assertTrue(runInProgress.isActive)
        loseAllLives(vm)
        assertTrue(runInProgress.isActive) // 11: the run is not saved yet
        vm.onGameOverHome()
        awaitExit()
        assertFalse(runInProgress.isActive)
    }

    // ---- 12 Kiki drops his banana ---------------------------------------------------------------

    @Test
    fun kikiDrops_firstClearOf9_shows12_soundTimeline_appPauseDoesNotPause_backIsKeepGoing() {
        val vm = vm(n = 9)
        tapInOrder(vm, 1..9)
        frames(vm, 600)
        val twelve = ui(vm).kikiDrops
        assertEquals(KikiDropsUi(Mode.ENDLESS, you = 10, kiki = 9, reward = 5, date = LocalDate.of(2026, 12, 10)), twelve)
        assertTrue(exits.isEmpty()) // 12 is drawn by the play screen
        // heavy + sfx_kiki_shock on the first frame; music off.
        assertTrue(events.contains(Event(null, HapticKind.HEAVY, 1f)))
        assertTrue(events.contains(Event(Sfx.KIKI_SHOCK, null, 1f)))
        assertEquals(MusicScene.MENU, scenes.last())
        assertEquals(true, stings.last())
        // the "10" slam (double tick), the thud when the banana lands, the fanfare after it, music back.
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(230 + 500))
        assertEquals(HapticKind.DOUBLE_TICK, events.last().haptic)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(400))
        assertEquals(Sfx.BANANA_THUD, events.last().sound)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(300))
        assertEquals(Sfx.STING_FANFARE, events.last().sound)
        assertEquals(true, stings.last())
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(2_200))
        assertEquals(false, stings.last())

        vm.onAppPaused() // nothing runs on 12
        assertNull(ui(vm).leave)
        vm.onBack() // = Keep going
        assertEquals(10, ui(vm).n)
        assertEquals(Phase.MEMORIZE, ui(vm).phase)
        assertEquals(MusicScene.BOARD, scenes.last())
        // +5 beat_kiki was written when 12 showed, before any run end (no RunResult yet).
        assertEquals(listOf(5 to "beat_kiki_endless"), runBlocking { env.ledger.all() }.map { it.amount to it.reason })
        assertTrue(runBlocking { env.runs.results.first() }.isEmpty())
    }

    @Test
    fun runEnd_after12_writesResult_andNewBest_beatKikiAlreadyThere_once() {
        val vm = vm(n = 9)
        tapInOrder(vm, 1..9)
        frames(vm, 600)
        vm.onKeepGoing()
        loseAllLives(vm)
        assertEquals(Phase.GAME_OVER, ui(vm).phase)
        assertTrue(ui(vm).gameOver!!.newBest)
        vm.onGameOverHome()
        awaitExit()
        val rows = runBlocking { env.ledger.all() }.map { it.amount to it.reason }
        assertEquals(listOf(5 to "beat_kiki_endless", 1 to "new_best"), rows)
        assertEquals(9, runBlocking { env.runs.best(Mode.ENDLESS) })
        // 11c counter: one game over counted (no interstitial: none loaded, first session).
        assertEquals(1, runBlocking { env.adState.adState.first() }.gameOversSinceInterstitial)
    }

    @Test
    fun kikiDrops_notAgain_whenTheLedgerHasTheRow() {
        runBlocking {
            env.recorder.recordKikiWin(Mode.ENDLESS)
        }
        val vm = vm(n = 9)
        tapInOrder(vm, 1..9)
        frames(vm, 600)
        assertNull(ui(vm).kikiDrops)
        assertEquals(10, ui(vm).n)
    }

    // ---- 11 Game over --------------------------------------------------------------------------

    private fun loseAllLives(vm: PlayViewModel) {
        while (ui(vm).phase != Phase.GAME_OVER) {
            val start = if (ui(vm).mode == Mode.REVERSE) ui(vm).n else 1
            if (ui(vm).phase == Phase.MEMORIZE) vm.onTileDown(start)
            vm.onTileDown(ui(vm).n) // wrong (expects 2)
            frames(vm, 1_200)
        }
    }

    private fun awaitExit() {
        val end = System.currentTimeMillis() + 5_000
        while (exits.isEmpty() && System.currentTimeMillis() < end) {
            idle()
            Thread.sleep(5)
        }
        assertEquals(PlayExit.Home, exits.lastOrNull())
    }

    @Test
    fun gameOver_11a_laughs_heavy_stingThenMusicBack_secondChanceOffered() {
        val vm = vm()
        loseAllLives(vm)
        val over = ui(vm).gameOver!!
        assertFalse(over.newBest) // score 0, best 0
        assertEquals(SecondChanceUi.Offer(n = 4, lives = 1, cost = 3, canPay = false, ad = RewardedOffer.NoAd), over.secondChance)
        val last = events.takeLast(3)
        assertEquals(listOf(Event(null, HapticKind.HEAVY, 1f), Event(Sfx.GAME_OVER, null, 1f), Event(Sfx.KIKI_LAUGH, null, 1f)), last)
        assertEquals(MusicScene.MENU, scenes.last())
        assertEquals(true, stings.last())
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(1_880))
        assertEquals(false, stings.last())
        vm.onAppPaused() // nothing to pause on 11
        assertNull(ui(vm).leave)
    }

    @Test
    fun gameOver_11b_newBest_clapsAndDoubleTicksAfterTheCountUp() {
        val vm = vm()
        tapInOrder(vm, 1..4)
        frames(vm, 600) // score 4 > best 0
        loseAllLives(vm)
        assertTrue(ui(vm).gameOver!!.newBest)
        assertTrue(events.contains(Event(Sfx.NEW_BEST, null, 1f)))
        assertTrue(events.contains(Event(Sfx.KIKI_CLAP, null, 1f)))
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(400))
        assertEquals(Event(null, HapticKind.DOUBLE_TICK, 1f), events.last())
    }

    @Test
    fun secondChance_3peels_sameN_oneLife_newLayout_onceThenUsed() {
        runBlocking { env.fund(3) }
        val vm = vm()
        tapInOrder(vm, 1..4)
        frames(vm, 600) // N = 5
        loseAllLives(vm)
        val seed = ui(vm).dealKey
        vm.onSecondChancePeels()
        awaitUi(vm) { it.phase == Phase.MEMORIZE }
        assertEquals(5, ui(vm).n)
        assertEquals(1, ui(vm).lives)
        assertTrue(ui(vm).dealKey != seed)
        assertEquals(MusicScene.BOARD, scenes.last())
        assertEquals(false, stings.last())
        assertEquals(listOf(-3 to "second_chance"), runBlocking { env.ledger.all() }.filter { it.amount < 0 }.map { it.amount to it.reason })
        loseAllLives(vm)
        assertEquals(SecondChanceUi.Used, ui(vm).gameOver!!.secondChance)
        vm.onSecondChancePeels() // used: nothing
        idle()
        assertEquals(Phase.GAME_OVER, ui(vm).phase)
    }

    @Test
    fun secondChance_shortOfPeels_orNoAd_doesNothing() {
        runBlocking { env.fund(2) }
        val vm = vm()
        loseAllLives(vm)
        vm.onSecondChancePeels()
        vm.onSecondChanceWatchAd() // stub: never loaded, never pays
        idle()
        assertEquals(Phase.GAME_OVER, ui(vm).phase)
        assertEquals(2, runBlocking { env.ledger.balance.first() })
    }

    @Test
    fun playAgain_savesTheRun_thenANewRunHere() {
        val vm = vm()
        tapInOrder(vm, 1..4)
        frames(vm, 600)
        loseAllLives(vm)
        vm.onPlayAgain()
        awaitUi(vm) { it.phase == Phase.MEMORIZE && it.lives == 3 }
        assertEquals(4, ui(vm).n)
        assertTrue(exits.isEmpty())
        assertEquals(4, runBlocking { env.runs.best(Mode.ENDLESS) })
        assertEquals(MusicScene.BOARD, scenes.last())
    }

    @Test
    fun gameOver_back_savesAndGoesHome_once() {
        val vm = vm()
        loseAllLives(vm)
        vm.onBack()
        vm.onBack()
        vm.onGameOverHome()
        awaitExit()
        idle()
        assertEquals(1, exits.size)
        assertEquals(1, runBlocking { env.runs.results.first() }.size)
    }

    // ---- Daily Bunch (P08) ----------------------------------------------------------------------

    private val day = "2026-12-03"

    private fun dailyVm(): PlayViewModel = vm(route = PlayRoute(Mode.DAILY, dateIso = day))

    /** A Daily VM on a date that has a row already: it never shows a board. */
    private fun dailyVmNoBoard(): PlayViewModel {
        val vm = PlayViewModel(
            PlayRoute(Mode.DAILY, dateIso = day),
            Logic.rules, env.runs, env.ledger, env.settings, env.unlocks, feedback, env.clock,
            env.recorder, env.dailyRecorder,
            InterstitialCheck(env.adState, env.pacing, gate, ads, env.onboarding, noLog),
            RewardedAds(env.adState, env.pacing, gate, ads, env.onboarding, noLog),
            runInProgress,
        )
        scope.launch { vm.exit.collect { exits += it } }
        return vm
    }

    private fun awaitExitOf(expected: PlayExit) {
        val end = System.currentTimeMillis() + 5_000
        while (exits.lastOrNull() != expected && System.currentTimeMillis() < end) {
            idle()
            Thread.sleep(5)
        }
        assertEquals(expected, exits.lastOrNull())
    }

    private fun clearBoard(vm: PlayViewModel) {
        tapInOrder(vm, 1..ui(vm).n)
        frames(vm, 600)
    }

    private fun missBoard(vm: PlayViewModel) {
        vm.onTileDown(1)
        vm.onTileDown(ui(vm).n) // wrong: the one life goes
        frames(vm, 1_200)
    }

    private fun savedBoards(): Int = runBlocking { env.dailyRecorder.result(day) }?.boards?.size ?: -1

    private fun awaitSaved(count: Int) {
        val end = System.currentTimeMillis() + 5_000
        while (savedBoards() != count && System.currentTimeMillis() < end) {
            idle()
            Thread.sleep(5)
        }
        assertEquals(count, savedBoards())
    }

    @Test
    fun daily_fiveSeededBoards_oneLife_noStealBar_missMovesOn() {
        val vm = dailyVm()
        val deal = Boards.daily(day, Logic.rules.run.dailyBoards)
        assertEquals(5, ui(vm).n)
        assertEquals(deal[0], ui(vm).tiles.map { it.tile })
        assertEquals(1, ui(vm).lives)
        assertNull(ui(vm).stealBar)
        assertEquals(DailyHeaderUi(board = 1, boards = 5), ui(vm).dailyHeader)
        // The DailyState row exists from the start (crash-proof), with no board yet.
        assertEquals(0, savedBoards())

        clearBoard(vm)
        assertEquals(deal[1], ui(vm).tiles.map { it.tile })
        missBoard(vm) // no game over, no second chance: the next board starts
        assertEquals(Phase.MEMORIZE, ui(vm).phase)
        assertNull(ui(vm).gameOver)
        assertEquals(7, ui(vm).n)
        assertEquals(deal[2], ui(vm).tiles.map { it.tile })
        assertEquals(1, ui(vm).lives)
        assertEquals(DailyHeaderUi(board = 3, boards = 5), ui(vm).dailyHeader)
        awaitSaved(2)
    }

    @Test
    fun daily_allFivePlayed_12onBoard5_thenTheResult_complete3once_beatKikiDaily() {
        val vm = dailyVm()
        clearBoard(vm)
        missBoard(vm)
        clearBoard(vm)
        clearBoard(vm)
        clearBoard(vm) // N = 9: Kiki's line
        assertNotNull(ui(vm).kikiDrops)
        vm.onKeepGoing()
        awaitExitOf(PlayExit.DailyResult(day))
        val result = runBlocking { env.dailyRecorder.result(day) }!!
        assertEquals(listOf(true, false, true, true, true), result.boards.sortedBy { it.index }.map { it.cleared })
        assertEquals(4, result.state.boardsCleared)
        assertTrue(result.state.completed)
        val rows = runBlocking { env.ledger.all() }.map { it.amount to it.reason }.sortedBy { it.second }
        assertEquals(listOf(5 to "beat_kiki_daily", 3 to "daily_complete"), rows)
        // No RunResult and no 11c count for the Daily.
        assertTrue(runBlocking { env.runs.results.first() }.isEmpty())
        assertEquals(0, runBlocking { env.adState.adState.first() }.gameOversSinceInterstitial)
    }

    @Test
    fun daily_allFiveMissed_isStillComplete_noTwelve() {
        val vm = dailyVm()
        repeat(5) { missBoard(vm) }
        awaitExitOf(PlayExit.DailyResult(day))
        val result = runBlocking { env.dailyRecorder.result(day) }!!
        assertEquals(0, result.state.boardsCleared)
        assertTrue(result.state.completed)
        assertEquals(listOf(3 to "daily_complete"), runBlocking { env.ledger.all() }.map { it.amount to it.reason })
    }

    @Test
    fun daily_leaveEarly_notComplete_noReward_andTheDateIsNotPlayedAgain() {
        val vm = dailyVm()
        clearBoard(vm)
        vm.onTileDown(1)
        vm.onBack()
        assertTrue(ui(vm).leave!!.daily)
        vm.onLeave()
        awaitExitOf(PlayExit.Home)
        awaitSaved(1)
        assertFalse(runBlocking { env.dailyRecorder.result(day) }!!.state.completed)
        assertTrue(runBlocking { env.ledger.all() }.isEmpty())
        exits.clear()
        dailyVmNoBoard()
        awaitExitOf(PlayExit.DailyDone(day))
    }

    @Test
    fun daily_killedMidBunch_nextOpenShowsTheBoardsSoFar_neverAReplay() {
        val vm = dailyVm()
        clearBoard(vm)
        missBoard(vm)
        awaitSaved(2)
        // The process dies here (nothing else runs); the app opens the Daily again.
        dailyVmNoBoard()
        awaitExitOf(PlayExit.DailyDone(day))
        assertEquals(2, savedBoards())
        assertTrue(runBlocking { env.ledger.all() }.isEmpty())
        assertEquals(1, ui(vm).lives) // the old VM is untouched
    }

    @Test
    fun daily_kikiAlreadyBeatenInDaily_board5ClearGoesStraightToTheResult() {
        runBlocking { env.recorder.recordKikiWin(Mode.DAILY) }
        val vm = dailyVm()
        repeat(5) { clearBoard(vm) }
        assertNull(ui(vm).kikiDrops)
        awaitExitOf(PlayExit.DailyResult(day))
    }
}
