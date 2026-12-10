package com.simobr.bananabrain.feature.play

import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.domain.Logic
import com.simobr.bananabrain.core.domain.board.Tile
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.run.FailCause
import com.simobr.bananabrain.core.domain.run.Phase
import com.simobr.bananabrain.core.domain.run.RunReducer
import com.simobr.bananabrain.core.domain.run.RunState
import com.simobr.bananabrain.feature.play.state.AdOfferUi
import com.simobr.bananabrain.feature.play.state.PlayExtras
import java.time.LocalDate

/**
 * The example board of 06–10 (N = 8), read from design/specs/06: slot box minus its translate
 * gives the slot, the translate is (dx, dy), the inner matrix the rotation.
 */
object DesignBoard {
    val tiles = listOf(
        Tile(number = 1, slot = 6, dx = 2, dy = -3, rot = -8),
        Tile(number = 2, slot = 4, dx = -3, dy = 2, rot = 12),
        Tile(number = 3, slot = 15, dx = 1, dy = 3, rot = -14),
        Tile(number = 4, slot = 13, dx = -2, dy = -1, rot = 6),
        Tile(number = 5, slot = 22, dx = 3, dy = 2, rot = -4),
        Tile(number = 6, slot = 29, dx = -1, dy = -3, rot = 10),
        Tile(number = 7, slot = 31, dx = 2, dy = 1, rot = -12),
        Tile(number = 8, slot = 33, dx = -3, dy = 0, rot = 14),
    )

    private const val SEED = 8L

    /** A run of [mode] at N = 8 on the design board, in MEMORIZE with 3 lives. */
    fun memorize(mode: Mode = Mode.ENDLESS): RunState =
        RunReducer(Logic.run) { SEED }.start(mode, previousBest = 7, kikiBeatenBefore = false, startN = 8).state
            .copy(board = tiles)

    /** 07: three peeled, two lives, 5.8 s of 11.6 left. */
    fun recall(): RunState = memorize().copy(
        phase = Phase.RECALL,
        lives = 2,
        score = 7,
        peeled = setOf(1, 2, 3),
        expected = 4,
        timerLeftMs = 5_800,
    )

    /** 08: all 8 peeled, 3.1 s left. */
    fun levelClear(): RunState = recall().copy(phase = Phase.LEVEL_CLEAR, peeled = (1..8).toSet(), score = 8, timerLeftMs = 3_100)

    /** 09: tapped 6, needed 4; one life left, 4.2 s on the clock. */
    fun wrongTap(): RunState = recall().copy(
        phase = Phase.FAIL_REVEAL,
        lives = 1,
        failCause = FailCause.WRONG_TAP,
        wrongTile = 6,
        timerLeftMs = 4_200,
    )

    /** 11: lives gone at N = 8 after [durationMs] of play. */
    fun gameOver(score: Int, previousBest: Int, durationMs: Long, secondChanceUsed: Boolean): RunState = memorize().copy(
        phase = Phase.GAME_OVER,
        lives = 0,
        score = score,
        previousBest = previousBest,
        durationMs = durationMs,
        secondChanceUsed = secondChanceUsed,
    )

    val extras = PlayExtras(
        balance = 23,
        economy = Logic.economy,
        colourBlind = false,
        outfit = KikiOutfit.None,
        ad = AdOfferUi.Available(2, 5),
        today = LocalDate.of(2026, 11, 29),
    )
}
