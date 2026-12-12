package com.simobr.bananabrain.feature.play.state

import com.simobr.bananabrain.core.ads.RewardedOffer
import com.simobr.bananabrain.core.designsystem.component.BoardTile
import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.designsystem.component.KikiPose
import com.simobr.bananabrain.core.designsystem.component.PowerUpState
import com.simobr.bananabrain.core.designsystem.component.TileState
import com.simobr.bananabrain.core.designsystem.component.TileTransition
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.rules.EconomyRules
import com.simobr.bananabrain.core.domain.rules.KIKI_BEAT_SCORE
import com.simobr.bananabrain.core.domain.rules.RunRules
import com.simobr.bananabrain.core.domain.run.FailCause
import com.simobr.bananabrain.core.domain.run.Phase
import com.simobr.bananabrain.core.domain.run.RunState
import java.time.LocalDate

/** What the run state alone does not know. [today] = local date (12 and its share card). */
data class PlayExtras(
    val balance: Int,
    val economy: EconomyRules,
    val colourBlind: Boolean,
    val outfit: KikiOutfit,
    val ad: RewardedOffer,
    val today: LocalDate,
    /** A rewarded ad is on screen (or opening): its buttons wait. */
    val adShowing: Boolean = false,
    /** 23a: the tapped ad failed to show; "No ad right now, try again later" for 4 s. */
    val adSnackbar: Boolean = false,
) {
    val stealCost: Int get() = economy.stealCost
}

private const val MS_PER_TENTH = 100L

/** Bananas in the HUD: the Daily's lives per board, else the mode's starting lives. */
private fun RunState.maxLives(rules: RunRules): Int = if (daily != null) rules.dailyLivesPerBoard else rules.lives

/** Pure: run state → what the play screen draws (06–10, 23d, 23g–i). */
/**
 * [stealRevealedHere]: Steal was used on this very layout, so its reveal fades in and out (10). A
 * replay after a fail keeps "used this level" but deals a new layout, which Blitz flips again.
 */
fun RunState.toPlayUi(rules: RunRules, extras: PlayExtras, stealRevealedHere: Boolean = false): PlayUiState = PlayUiState(
    mode = mode,
    n = n,
    lives = lives,
    // The Daily has 1 life per board (LOGIC): its HUD shows one banana, not Endless' three.
    maxLives = maxLives(rules),
    phase = phase,
    dealKey = seed,
    tiles = board.map { BoardTile(it, tileState(it.number)) },
    pill = pill(rules),
    kiki = kikiPose(rules),
    outfit = extras.outfit,
    timerCaption = when {
        paused -> TimerCaption.Paused
        phase == Phase.MEMORIZE && mode == Mode.BLITZ -> TimerCaption.StartsWhenTheyHide
        else -> null
    },
    // The banana that drops is the one just lost (index = lives left); "−1" shows under the last slot.
    lostLife = if (phase == Phase.FAIL_REVEAL && !paused) lives.coerceIn(0, maxLives(rules) - 1) else null,
    levelClear = if (phase == Phase.LEVEL_CLEAR) {
        val next = nextN(rules)
        LevelClearUi(n = n, next = next, nextIsKikisNumber = next == KIKI_BEAT_SCORE)
    } else {
        null
    },
    stealBar = if (daily != null) null else stealBar(extras),
    dailyHeader = daily?.let { DailyHeaderUi(board = it.index + 1, boards = it.boards.size) },
    stealCost = extras.stealCost,
    stealSheet = if (stealSheetOpen) {
        StealSheetUi(extras.stealCost, extras.balance, extras.ad, (rules.stealRevealMs / MS_PER_TENTH).toInt())
    } else {
        null
    },
    leave = if (paused) LeaveUi(level = n, score = score, daily = daily != null) else null,
    colourBlind = extras.colourBlind,
    adShowing = extras.adShowing,
    adSnackbar = extras.adSnackbar,
    inputEnabled = !paused && !stealSheetOpen && !stealRevealing &&
        (phase == Phase.MEMORIZE || phase == Phase.RECALL),
    // 10: the steal reveal fades in and out; 23g: Blitz flips its tiles to hidden; else at once.
    tileTransition = when {
        stealRevealedHere -> TileTransition.Fade
        mode == Mode.BLITZ -> TileTransition.Flip
        else -> TileTransition.Snap
    },
    kikiChewing = phase == Phase.RECALL && !paused && !stealSheetOpen && !stealRevealing,
    gameOver = if (phase == Phase.GAME_OVER) gameOverUi(rules, extras) else null,
    kikiDrops = if (phase == Phase.KIKI_DROPS) {
        // The Daily's 12 and card carry the bunch's own date (it keeps it across midnight).
        val date = daily?.let { LocalDate.parse(it.dateIso) } ?: extras.today
        KikiDropsUi(mode, you = minOf(n + 1, rules.nMax), kiki = KIKI_BEAT_SCORE, reward = extras.economy.beatKiki, date = date)
    } else {
        null
    },
)

/** N after this level: N + 1 up to the cap; in the Daily the next board's N, none after the last. */
private fun RunState.nextN(rules: RunRules): Int? {
    val d = daily ?: return minOf(n + 1, rules.nMax)
    return d.boards.getOrNull(d.index + 1)?.size
}

/** 11a / 11b: score = highest N cleared; Second chance once per run, 3 peels or a rewarded ad. */
private fun RunState.gameOverUi(rules: RunRules, extras: PlayExtras) = GameOverUi(
    mode = mode,
    score = score,
    best = maxOf(previousBest, score),
    kikiLine = KIKI_BEAT_SCORE,
    durationMs = durationMs,
    newBest = isNewBest,
    newBestPeels = extras.economy.newBest,
    secondChance = if (secondChanceUsed) {
        SecondChanceUi.Used
    } else {
        val cost = extras.economy.secondChanceCost
        SecondChanceUi.Offer(n = n, lives = rules.secondChanceLives, cost = cost, canPay = extras.balance >= cost, ad = extras.ad)
    },
)

/** Tile looks per LOGIC + captions; while paused the board is covered (nothing to peek at). */
fun RunState.tileState(number: Int): TileState {
    val isPeeled = number in peeled
    if (paused) return if (isPeeled) TileState.Peeled else TileState.Hidden
    return when (phase) {
        Phase.MEMORIZE -> TileState.Showing
        Phase.RECALL -> when {
            isPeeled -> TileState.Peeled
            stealRevealing -> TileState.Showing
            else -> TileState.Hidden
        }
        Phase.LEVEL_CLEAR, Phase.KIKI_DROPS -> TileState.Peeled
        Phase.FAIL_REVEAL, Phase.GAME_OVER, Phase.BUNCH_DONE -> when {
            isPeeled -> TileState.Peeled
            number == wrongTile -> TileState.Wrong
            else -> TileState.Missed
        }
    }
}

/** LOGIC "Kiki poses": eating on the timer, nervous from N = 8, laughing on a miss, shocked at 12. */
fun RunState.kikiPose(rules: RunRules): KikiPose = when (phase) {
    Phase.RECALL -> KikiPose.Eating
    Phase.FAIL_REVEAL, Phase.GAME_OVER -> KikiPose.Laughing
    Phase.BUNCH_DONE -> KikiPose.Clapping
    Phase.KIKI_DROPS -> KikiPose.Shocked
    Phase.MEMORIZE, Phase.LEVEL_CLEAR -> if (n >= rules.nervousFromN) KikiPose.Nervous else KikiPose.Idle
}

private fun RunState.pill(rules: RunRules): PillUi? {
    if (paused) return null
    return when (phase) {
        Phase.MEMORIZE -> if (mode == Mode.BLITZ) {
            PillUi.Watch((rules.blitzFlashMs / MS_PER_TENTH).toInt())
        } else {
            PillUi.TapToStart(if (mode == Mode.REVERSE) n else 1)
        }
        Phase.FAIL_REVEAL -> when (failCause) {
            FailCause.TIME_UP -> PillUi.TimeUp
            FailCause.WRONG_TAP -> PillUi.WrongTap(n, lastLife = lives == 0)
            null -> null
        }
        else -> null
    }
}

private fun RunState.stealBar(extras: PlayExtras): PowerUpState = when {
    stealUsedThisLevel && phase == Phase.RECALL -> PowerUpState.Used
    phase != Phase.RECALL || paused || stealRevealing -> PowerUpState.Disabled
    extras.balance >= extras.stealCost || extras.ad is RewardedOffer.Ready -> PowerUpState.Available
    else -> PowerUpState.Disabled
}
