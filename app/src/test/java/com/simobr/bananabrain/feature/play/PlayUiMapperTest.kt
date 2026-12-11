package com.simobr.bananabrain.feature.play

import com.simobr.bananabrain.core.designsystem.component.KikiPose
import com.simobr.bananabrain.core.designsystem.component.PowerUpState
import com.simobr.bananabrain.core.designsystem.component.TileState
import com.simobr.bananabrain.core.designsystem.component.TileTransition
import com.simobr.bananabrain.core.domain.Logic
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.run.FailCause
import com.simobr.bananabrain.core.domain.run.Phase
import com.simobr.bananabrain.feature.play.state.AdOfferUi
import com.simobr.bananabrain.feature.play.state.GameOverUi
import com.simobr.bananabrain.feature.play.state.KikiDropsUi
import com.simobr.bananabrain.feature.play.state.SecondChanceUi
import com.simobr.bananabrain.feature.play.state.LevelClearUi
import com.simobr.bananabrain.feature.play.state.LeaveUi
import com.simobr.bananabrain.feature.play.state.PillUi
import com.simobr.bananabrain.feature.play.state.TimerCaption
import com.simobr.bananabrain.feature.play.state.TimerSnapshot
import com.simobr.bananabrain.feature.play.state.toPlayUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayUiMapperTest {
    private val rules = Logic.run
    private val extras = DesignBoard.extras

    private fun states(ui: com.simobr.bananabrain.feature.play.state.PlayUiState) = ui.tiles.associate { it.number to it.state }

    @Test
    fun memorize06_allShowing_tap1Pill_nervousAt8_stealDisabled_inputOn() {
        val ui = DesignBoard.memorize().toPlayUi(rules, extras)
        assertTrue(states(ui).values.all { it == TileState.Showing })
        assertEquals(PillUi.TapToStart(1), ui.pill)
        assertEquals(KikiPose.Nervous, ui.kiki)
        assertEquals(PowerUpState.Disabled, ui.stealBar)
        assertTrue(ui.inputEnabled)
        assertNull(ui.timerCaption)
    }

    @Test
    fun daily_hudIsToldOneLife_showsOneBanana_endlessThree() {
        val daily = com.simobr.bananabrain.core.domain.run.RunReducer(rules) { error("no seed in the Daily") }
            .startDaily("2026-12-07", kikiBeatenBefore = false).state.toPlayUi(rules, extras)
        assertEquals(rules.dailyLivesPerBoard, daily.maxLives)
        assertEquals(1, daily.maxLives)
        assertEquals(1, daily.lives)
        assertEquals(rules.lives, DesignBoard.memorize().toPlayUi(rules, extras).maxLives)
    }

    @Test
    fun memorize_belowN8_kikiIdle() {
        val ui = DesignBoard.memorize().copy(n = 7).toPlayUi(rules, extras)
        assertEquals(KikiPose.Idle, ui.kiki)
    }

    @Test
    fun reverse23h_tapNToStart_blitz23g_watchPill_andBarCaption() {
        assertEquals(PillUi.TapToStart(8), DesignBoard.memorize(Mode.REVERSE).toPlayUi(rules, extras).pill)
        val blitz = DesignBoard.memorize(Mode.BLITZ).toPlayUi(rules, extras)
        assertEquals(PillUi.Watch(6), blitz.pill) // 0.6 s
        assertEquals(TimerCaption.StartsWhenTheyHide, blitz.timerCaption)
    }

    @Test
    fun recall07_peeledAndHidden_eating_noPill_stealAvailable() {
        val ui = DesignBoard.recall().toPlayUi(rules, extras)
        val st = states(ui)
        assertEquals(TileState.Peeled, st[1])
        assertEquals(TileState.Peeled, st[3])
        assertEquals(TileState.Hidden, st[4])
        assertEquals(TileState.Hidden, st[8])
        assertEquals(KikiPose.Eating, ui.kiki)
        assertNull(ui.pill)
        assertEquals(PowerUpState.Available, ui.stealBar)
    }

    @Test
    fun steal_usedThisLevel_showsUsed_cantAffordAndNoAd_disabled() {
        assertEquals(PowerUpState.Used, DesignBoard.recall().copy(stealUsedThisLevel = true).toPlayUi(rules, extras).stealBar)
        val broke = extras.copy(balance = 1, ad = AdOfferUi.Unavailable)
        assertEquals(PowerUpState.Disabled, DesignBoard.recall().toPlayUi(rules, broke).stealBar)
        assertEquals(PowerUpState.Available, DesignBoard.recall().toPlayUi(rules, broke.copy(ad = AdOfferUi.Available(0, 5))).stealBar)
    }

    @Test
    fun steal10_sheetOpen_stealReveal_showsUnpeeled_inputOff() {
        val sheet = DesignBoard.recall().copy(stealSheetOpen = true).toPlayUi(rules, extras)
        assertEquals(23, sheet.stealSheet?.balance)
        assertEquals(8, sheet.stealSheet?.revealTenths)
        assertFalse(sheet.inputEnabled)
        val reveal = DesignBoard.recall().copy(stealRevealLeftMs = 500, stealUsedThisLevel = true).toPlayUi(rules, extras)
        assertEquals(TileState.Showing, states(reveal)[4])
        assertEquals(TileState.Peeled, states(reveal)[1])
        assertFalse(reveal.inputEnabled)
    }

    @Test
    fun levelClear08_allPeeled_nextIsKikisNumber_inputLocked() {
        val ui = DesignBoard.levelClear().toPlayUi(rules, extras)
        assertTrue(states(ui).values.all { it == TileState.Peeled })
        assertEquals(LevelClearUi(8, 9, nextIsKikisNumber = true), ui.levelClear)
        assertEquals(LevelClearUi(5, 6, nextIsKikisNumber = false), DesignBoard.levelClear().copy(n = 5).toPlayUi(rules, extras).levelClear)
        assertFalse(ui.inputEnabled)
        assertEquals(KikiPose.Nervous, ui.kiki)
    }

    @Test
    fun wrongTap09_splat_missedOutlines_laughing_lifeLost() {
        val ui = DesignBoard.wrongTap().toPlayUi(rules, extras)
        val st = states(ui)
        assertEquals(TileState.Wrong, st[6])
        assertEquals(TileState.Missed, st[4])
        assertEquals(TileState.Missed, st[8])
        assertEquals(TileState.Peeled, st[2])
        assertEquals(KikiPose.Laughing, ui.kiki)
        assertEquals(PillUi.WrongTap(8, lastLife = false), ui.pill)
        assertEquals(1, ui.lostLife)
        assertFalse(ui.inputEnabled)
    }

    @Test
    fun timeUp_pillKikiAteItAll_noSplat_lastLifeWrongTap_shortPill() {
        val timeUp = DesignBoard.wrongTap().copy(failCause = FailCause.TIME_UP, wrongTile = null).toPlayUi(rules, extras)
        assertEquals(PillUi.TimeUp, timeUp.pill)
        assertFalse(timeUp.tiles.any { it.state == TileState.Wrong })
        val last = DesignBoard.wrongTap().copy(lives = 0).toPlayUi(rules, extras)
        assertEquals(PillUi.WrongTap(8, lastLife = true), last.pill)
    }

    @Test
    fun paused23d_boardCovered_noPill_pausedCaption_leaveDialog() {
        val ui = DesignBoard.memorize().copy(paused = true).toPlayUi(rules, extras)
        assertTrue(states(ui).values.all { it == TileState.Hidden }) // no peeking in MEMORIZE either
        assertNull(ui.pill)
        assertEquals(TimerCaption.Paused, ui.timerCaption)
        val recall = DesignBoard.recall().copy(paused = true).toPlayUi(rules, extras)
        assertEquals(LeaveUi(level = 8, score = 7), recall.leave)
        assertEquals(TileState.Peeled, states(recall)[1])
        assertFalse(recall.inputEnabled)
    }

    @Test
    fun colourBlind23i_flagPassesThrough() {
        assertTrue(DesignBoard.recall().toPlayUi(rules, extras.copy(colourBlind = true)).colourBlind)
    }

    @Test
    fun timer_pinkBelow25Percent_tenthsRoundUp() {
        val t = TimerSnapshot(leftMs = 2_899, totalMs = 11_600, pinkBelow = rules.pinkBelowFraction)
        assertTrue(t.low)
        assertFalse(t.copy(leftMs = 2_900).low)
        assertEquals(58, t.copy(leftMs = 5_800).tenthsLeft)
        assertEquals(1, t.copy(leftMs = 1).tenthsLeft)
        assertEquals(0, t.copy(leftMs = 0).tenthsLeft)
        assertEquals(0.5f, t.copy(leftMs = 5_800).fraction, 1e-6f)
    }

    @Test
    fun tileTransition_blitzFlips_stealRevealFadesOnlyOnItsLayout_elseSnaps() {
        assertEquals(TileTransition.Snap, DesignBoard.memorize().toPlayUi(rules, extras).tileTransition)
        assertEquals(TileTransition.Flip, DesignBoard.memorize(Mode.BLITZ).toPlayUi(rules, extras).tileTransition)
        val stolen = DesignBoard.recall().copy(stealUsedThisLevel = true, stealRevealLeftMs = 500)
        assertEquals(TileTransition.Fade, stolen.toPlayUi(rules, extras, stealRevealedHere = true).tileTransition)
        // A replay after a fail keeps "used this level" but is a new layout: Blitz flips it again.
        val replay = DesignBoard.memorize(Mode.BLITZ).copy(stealUsedThisLevel = true)
        assertEquals(TileTransition.Flip, replay.toPlayUi(rules, extras, stealRevealedHere = false).tileTransition)
    }

    @Test
    fun kikiChews_onlyWhileTheRecallTimerRuns() {
        assertTrue(DesignBoard.recall().toPlayUi(rules, extras).kikiChewing)
        assertFalse(DesignBoard.memorize().toPlayUi(rules, extras).kikiChewing)
        assertFalse(DesignBoard.recall().copy(paused = true).toPlayUi(rules, extras).kikiChewing)
        assertFalse(DesignBoard.recall().copy(stealSheetOpen = true).toPlayUi(rules, extras).kikiChewing)
        assertFalse(DesignBoard.recall().copy(stealRevealLeftMs = 500, stealUsedThisLevel = true).toPlayUi(rules, extras).kikiChewing)
        assertFalse(DesignBoard.levelClear().toPlayUi(rules, extras).kikiChewing)
    }

    @Test
    fun theMapperNeverDrawsJustPeeled_soNoHiddenNumberShows() {
        val states = listOf(DesignBoard.memorize(), DesignBoard.recall(), DesignBoard.levelClear(), DesignBoard.wrongTap())
            .flatMap { run -> run.toPlayUi(rules, extras).tiles.map { it.state } }
        assertFalse(TileState.JustPeeled in states)
        // In recall only peeled tiles carry a sticker; the next one (4) stays hidden.
        val recall = DesignBoard.recall().toPlayUi(rules, extras).tiles.associate { it.number to it.state }
        assertEquals(TileState.Hidden, recall[4])
    }

    // ---- 11 / 12 ------------------------------------------------------------------------------

    @Test
    fun gameOver11a_scoreBestKiki_secondChanceOffer_payableWith3() {
        val ui = DesignBoard.gameOver(score = 7, previousBest = 8, durationMs = 108_000, secondChanceUsed = false).toPlayUi(rules, extras)
        assertEquals(
            GameOverUi(
                mode = Mode.ENDLESS,
                score = 7,
                best = 8,
                kikiLine = 9,
                durationMs = 108_000,
                newBest = false,
                newBestPeels = 1,
                secondChance = SecondChanceUi.Offer(n = 8, lives = 1, cost = 3, canPay = true, ad = AdOfferUi.Available(2, 5)),
            ),
            ui.gameOver,
        )
        assertNull(ui.kikiDrops)
        val poor = DesignBoard.gameOver(7, 8, 1, false).toPlayUi(rules, extras.copy(balance = 2, ad = AdOfferUi.Unavailable))
        assertEquals(SecondChanceUi.Offer(8, 1, 3, canPay = false, ad = AdOfferUi.Unavailable), poor.gameOver!!.secondChance)
    }

    @Test
    fun gameOver11b_newBest_bestIsTheNewScore_secondChanceUsed() {
        val over = DesignBoard.gameOver(score = 8, previousBest = 7, durationMs = 132_000, secondChanceUsed = true).toPlayUi(rules, extras).gameOver!!
        assertTrue(over.newBest)
        assertEquals(8, over.best)
        assertEquals(SecondChanceUi.Used, over.secondChance)
    }

    @Test
    fun kikiDrops12_tenVsNine_plus5_today() {
        val run = DesignBoard.levelClear().copy(phase = Phase.KIKI_DROPS, n = 9, score = 9)
        val ui = run.toPlayUi(rules, extras)
        assertEquals(KikiDropsUi(Mode.ENDLESS, you = 10, kiki = 9, reward = 5, date = extras.today), ui.kikiDrops)
        assertNull(ui.gameOver)
        assertFalse(ui.inputEnabled)
    }
}

