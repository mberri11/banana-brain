package com.simobr.bananabrain.feature.onboarding.state

import androidx.compose.runtime.Immutable
import com.simobr.bananabrain.core.designsystem.component.BoardTile
import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.designsystem.component.KikiPose
import com.simobr.bananabrain.core.designsystem.component.TileState
import com.simobr.bananabrain.core.domain.tutorial.Coach
import com.simobr.bananabrain.core.domain.tutorial.TutorialState

/** 01: Kiki in the equipped outfit; [kikiLine] fills "I can do 9. Can you?". */
@Immutable
data class OnboardingUiState(val outfit: KikiOutfit, val kikiLine: Int)

/**
 * 02a / 02b. [coachArg] fills the coach line ("Find 2.", "Kiki starts at 4."). [ring] = the tile
 * with the hint ring ([ringPulses] on 02a, still after 4 s idle on 02b); [finger] = the tile the
 * finger points at (02a). [tapOne] = 02a's board, before 1 is tapped.
 */
@Immutable
data class TutorialUiState(
    val tiles: List<BoardTile>,
    val coach: Coach,
    val coachArg: Int,
    val ring: Int?,
    val ringPulses: Boolean,
    val finger: Int?,
    val tapOne: Boolean,
    val kiki: KikiPose,
    val outfit: KikiOutfit,
    val colourBlind: Boolean,
    val inputEnabled: Boolean,
)

object TutorialUiMapper {
    fun state(t: TutorialState, outfit: KikiOutfit, colourBlind: Boolean, startN: Int): TutorialUiState {
        val tapOne = t.peeled.isEmpty()
        val tiles = t.board.map { tile ->
            val state = when {
                tapOne -> TileState.Showing
                tile.number in t.peeled -> TileState.Peeled
                else -> TileState.Hidden
            }
            BoardTile(tile, state, shake = t.shakes[tile.number] ?: 0)
        }
        return TutorialUiState(
            tiles = tiles,
            coach = t.coach,
            coachArg = if (t.coach == Coach.GOT_IT) startN else t.expected,
            ring = if (tapOne) 1 else t.hint,
            ringPulses = tapOne,
            finger = if (tapOne) 1 else null,
            tapOne = tapOne,
            kiki = if (tapOne) KikiPose.Idle else KikiPose.Taunt,
            outfit = outfit,
            colourBlind = colourBlind,
            inputEnabled = t.doneMs == null,
        )
    }
}
