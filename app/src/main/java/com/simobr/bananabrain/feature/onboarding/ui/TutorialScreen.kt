package com.simobr.bananabrain.feature.onboarding.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.component.BananaBoard
import com.simobr.bananabrain.core.designsystem.component.BoardTile
import com.simobr.bananabrain.core.designsystem.component.CoachCard
import com.simobr.bananabrain.core.designsystem.component.FingerHint
import com.simobr.bananabrain.core.designsystem.component.HintRing
import com.simobr.bananabrain.core.designsystem.component.KikiTip
import com.simobr.bananabrain.core.designsystem.component.TileState
import com.simobr.bananabrain.core.designsystem.component.TileTransition
import com.simobr.bananabrain.core.designsystem.component.TutorialTopBar
import com.simobr.bananabrain.core.designsystem.theme.BananaAlpha
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.core.domain.tutorial.Coach
import com.simobr.bananabrain.feature.onboarding.state.TutorialUiState

/** 02's input: a tile pressed (finger down), Skip. */
data class TutorialActions(
    val onTile: (Int) -> Unit = {},
    val onSkip: () -> Unit = {},
)

/**
 * 02a / 02b "How to play" on jungle: the header (title + Skip), the coach card, the fixed board
 * (320 × 448, the play field's slots and tiles), Kiki's tip at the bottom. 02a deals the board
 * with the ring pulsing and the finger bobbing on 1. 02b ([revealOnEnter]) opens on 02a's last
 * frame and turns it: 1 peels (220 ms), the others flip to hidden (180 ms, 30 ms apart).
 */
@Composable
fun TutorialScreen(
    state: TutorialUiState,
    actions: TutorialActions,
    modifier: Modifier = Modifier,
    revealOnEnter: Boolean = false,
) {
    val sizes = BananaTheme.sizes
    val spacing = BananaTheme.spacing
    var entered by rememberSaveable { mutableStateOf(!revealOnEnter) }
    LaunchedEffect(Unit) { entered = true }
    val tiles = if (entered) state.tiles else state.tiles.map { it.copy(state = TileState.Showing) }
    val words = rememberTileWords()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BananaColors.Jungle)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = spacing.s20),
    ) {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars.union(WindowInsets(top = spacing.safeTop))))
        Column(Modifier.weight(1f).fillMaxWidth()) {
            TutorialTopBar(
                title = stringResource(R.string.tutorial_title),
                skip = stringResource(R.string.onboarding_skip),
                onSkip = actions.onSkip,
            )
            CoachCard(coachLine(state), Modifier.padding(top = sizes.coachTop))
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .padding(top = sizes.tutorialBoardTop)
                    .weight(1f, fill = false)
                    .fillMaxWidth(),
            ) {
                BananaBoard(
                    tiles = tiles,
                    dealKey = 0L,
                    onTileDown = actions.onTile,
                    tileDescription = words,
                    colourBlind = state.colourBlind,
                    inputEnabled = state.inputEnabled,
                    transition = TileTransition.FlipStaggered,
                    deal = !revealOnEnter,
                    under = { bt ->
                        if (bt.number == state.ring) {
                            HintRing(pulse = state.ringPulses, alpha = if (state.ringPulses) BananaAlpha.hintRingStart else BananaAlpha.hintRingIdle)
                        }
                    },
                    over = { bt -> if (bt.number == state.finger) FingerHint() },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        KikiTip(
            text = stringResource(if (state.tapOne) R.string.tutorial_tip_tap_one else R.string.tutorial_tip_next),
            pose = state.kiki,
            outfit = state.outfit,
            modifier = Modifier.padding(top = spacing.s8),
        )
        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars.union(WindowInsets(bottom = spacing.safeBottom))))
    }
}

@Composable
private fun coachLine(state: TutorialUiState): String = when (state.coach) {
    Coach.TAP_ONE -> stringResource(R.string.tutorial_coach_tap_one)
    Coach.NEXT -> stringResource(R.string.tutorial_coach_next)
    Coach.NOT_THAT_ONE -> stringResource(R.string.tutorial_coach_wrong, state.coachArg)
    Coach.GOT_IT -> stringResource(R.string.tutorial_coach_done, state.coachArg)
}

@Composable
private fun rememberTileWords(): (BoardTile) -> String {
    val showing = stringResource(R.string.tutorial_cd_tile_showing)
    val hidden = stringResource(R.string.tutorial_cd_tile_hidden)
    val peeled = stringResource(R.string.tutorial_cd_tile_peeled)
    return remember(showing, hidden, peeled) {
        { bt ->
            when (bt.state) {
                TileState.Hidden -> hidden
                TileState.Peeled, TileState.Peeling, TileState.JustPeeled -> String.format(peeled, bt.number)
                else -> String.format(showing, bt.number)
            }
        }
    }
}
