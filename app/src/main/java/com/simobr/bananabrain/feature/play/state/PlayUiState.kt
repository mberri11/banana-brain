package com.simobr.bananabrain.feature.play.state

import androidx.compose.runtime.Immutable
import com.simobr.bananabrain.core.ads.RewardedOffer
import com.simobr.bananabrain.core.designsystem.component.BoardTile
import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.designsystem.component.KikiPose
import com.simobr.bananabrain.core.designsystem.component.PowerUpState
import com.simobr.bananabrain.core.designsystem.component.TileTransition
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.run.Phase
import java.time.LocalDate
import kotlin.math.ceil

/** The pill under the timer (06, 09, 23g, 23h). */
sealed interface PillUi {
    /** 06 / 23h "Tap 1 to start" / "Tap 8 to start" (cream, pulsing). */
    data class TapToStart(val number: Int) : PillUi

    /** 23g "Watch! 0.6 s" (banana). [tenths] = flash length in tenths of a second. */
    data class Watch(val tenths: Int) : PillUi

    /** 09 "Wrong banana! Same 8, new layout." (banana). [lastLife]: no replay follows. */
    data class WrongTap(val n: Int, val lastLife: Boolean) : PillUi

    /** 09 timeout: "Kiki ate it all!" (banana). */
    data object TimeUp : PillUi
}

/** Words over the timer bar. */
enum class TimerCaption { StartsWhenTheyHide, Paused }

/** 08: "8 cleared!" and "Next: 9. That's Kiki's number." [next] null: the Daily's last board. */
data class LevelClearUi(val n: Int, val next: Int?, val nextIsKikisNumber: Boolean)


/** 10 Steal his banana sheet. [revealTenths]: "again for 0.8 s" (content steal.revealS). */
data class StealSheetUi(val cost: Int, val balance: Int, val ad: RewardedOffer, val revealTenths: Int) {
    val canPay: Boolean get() = balance >= cost
}

/**
 * 11a / 11b Game over. [best] = the best in this mode including this run ("Best 8 · Kiki 9").
 * [newBest]: Kiki claps, "New best · +[newBestPeels]".
 */
data class GameOverUi(
    val mode: Mode,
    val score: Int,
    val best: Int,
    val kikiLine: Int,
    val durationMs: Long,
    val newBest: Boolean,
    val newBestPeels: Int,
    val secondChance: SecondChanceUi,
)

/** 11a offers Second chance (once per run); 11b says it was used. Never in Daily (no game over there). */
sealed interface SecondChanceUi {
    /** "Keep going at [n] with [lives] life." · "[cost] peels" · "Watch ad". */
    data class Offer(val n: Int, val lives: Int, val cost: Int, val canPay: Boolean, val ad: RewardedOffer) : SecondChanceUi
    data object Used : SecondChanceUi
}

/**
 * 12 Kiki drops his banana, and the 13a card it shares: "[you] vs [kiki]" (the level reached
 * after clearing 9, vs Kiki's 9), "+[reward] first win in [mode]", the local [date].
 */
data class KikiDropsUi(val mode: Mode, val you: Int, val kiki: Int, val reward: Int, val date: LocalDate)

/**
 * 23d "Leave this run?": "You're on level 8. Leaving ends the run with a score of 7."
 * [daily]: 14 caption "Leave the Daily Bunch? Today's try ends and counts as played."
 */
data class LeaveUi(val level: Int, val score: Int, val daily: Boolean = false)

@Immutable
data class PlayUiState(
    val mode: Mode,
    val n: Int,
    val lives: Int,
    val maxLives: Int,
    val phase: Phase,
    /** Changes with every new layout: the board deals again. */
    val dealKey: Long,
    val tiles: List<BoardTile>,
    val pill: PillUi?,
    val kiki: KikiPose,
    val outfit: KikiOutfit,
    val timerCaption: TimerCaption?,
    /** Index of the life lost on this board (09 drop + "−1"), else null. */
    val lostLife: Int?,
    val levelClear: LevelClearUi?,
    /** Null in the Daily Bunch: no power-ups, so no bar. */
    val stealBar: PowerUpState?,
    val stealCost: Int,
    val stealSheet: StealSheetUi?,
    val leave: LeaveUi?,
    val colourBlind: Boolean,
    val inputEnabled: Boolean,
    /** How tiles go between showing and hidden: 23g Blitz flip, 10 steal fade, else at once. */
    val tileTransition: TileTransition = TileTransition.Snap,
    /** Kiki chews while the recall timer runs (not paused, no sheet, no steal reveal). */
    val kikiChewing: Boolean = false,
    /** 11a / 11b over everything. */
    val gameOver: GameOverUi? = null,
    /** 12 over the frozen board. */
    val kikiDrops: KikiDropsUi? = null,
    /** In the Daily Bunch: the header reads "Daily · board [DailyHeaderUi.board] of [DailyHeaderUi.boards]". */
    val dailyHeader: DailyHeaderUi? = null,
    /** A rewarded ad (Steal / Second chance) is opening or on screen: its button shows "Loading ad…". */
    val adShowing: Boolean = false,
    /** 23a snackbar: the tapped ad failed just then. */
    val adSnackbar: Boolean = false,
)

/** The Daily's header: board [board] (1-based) of [boards]. */
@Immutable
data class DailyHeaderUi(val board: Int, val boards: Int)

/**
 * Kiki's banana, read by the timer bar while drawing (never by the board): time left, total,
 * and the pink threshold (LOGIC: pink below 25 % remaining).
 */
@Immutable
data class TimerSnapshot(val leftMs: Long, val totalMs: Long, val pinkBelow: Double) {
    val fraction: Float get() = if (totalMs <= 0L) 0f else (leftMs.toDouble() / totalMs).toFloat()
    val low: Boolean get() = totalMs > 0L && leftMs.toDouble() / totalMs < pinkBelow

    /** Seconds left in tenths, rounded up, so "0.0 s" only shows when the banana is gone. */
    val tenthsLeft: Int get() = ceil(leftMs / MS_PER_TENTH).toInt()

    companion object {
        private const val MS_PER_TENTH = 100.0
        val Empty = TimerSnapshot(0L, 0L, 0.0)
    }
}
