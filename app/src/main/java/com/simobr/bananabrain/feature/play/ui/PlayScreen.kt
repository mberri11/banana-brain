package com.simobr.bananabrain.feature.play.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.res.stringResource
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.component.BananaBoard
import com.simobr.bananabrain.core.designsystem.component.BananaIcon
import com.simobr.bananabrain.core.designsystem.component.BananaTextButton
import com.simobr.bananabrain.core.designsystem.component.BoardTile
import com.simobr.bananabrain.core.designsystem.component.ButtonSize
import com.simobr.bananabrain.core.designsystem.component.DialogSurface
import com.simobr.bananabrain.core.designsystem.component.FallingLeaves
import com.simobr.bananabrain.core.designsystem.component.KikiImage
import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.designsystem.component.KikiPose
import com.simobr.bananabrain.core.designsystem.component.LevelClearBanner
import com.simobr.bananabrain.core.designsystem.component.PillTone
import com.simobr.bananabrain.core.designsystem.component.PlayTopBar
import com.simobr.bananabrain.core.designsystem.component.PowerUpBar
import com.simobr.bananabrain.core.designsystem.component.PrimaryButton
import com.simobr.bananabrain.core.designsystem.component.Scrim
import com.simobr.bananabrain.core.designsystem.component.SecondaryButton
import com.simobr.bananabrain.core.designsystem.component.SecondaryButtonState
import com.simobr.bananabrain.core.designsystem.component.SheetSurface
import com.simobr.bananabrain.core.designsystem.component.StatusPill
import com.simobr.bananabrain.core.designsystem.component.TileState
import com.simobr.bananabrain.core.designsystem.component.TimerBar
import com.simobr.bananabrain.core.designsystem.modifier.rounded
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaMotion
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.ads.RewardedOffer
import com.simobr.bananabrain.core.ads.ui.rewardedUnavailableCaption
import com.simobr.bananabrain.core.designsystem.component.TimedSnackbar
import com.simobr.bananabrain.feature.play.state.LeaveUi
import com.simobr.bananabrain.feature.play.state.PillUi
import com.simobr.bananabrain.feature.play.state.PlayUiState
import com.simobr.bananabrain.feature.play.state.StealSheetUi
import com.simobr.bananabrain.feature.play.state.TimerCaption
import com.simobr.bananabrain.feature.play.state.TimerSnapshot
import java.text.NumberFormat

/** Everything the play screen can ask for. */
data class PlayActions(
    val onTileDown: (Int) -> Unit = {},
    val onPause: () -> Unit = {},
    val onKeepPlaying: () -> Unit = {},
    val onLeave: () -> Unit = {},
    val onStealBar: () -> Unit = {},
    val onStealUsePeels: () -> Unit = {},
    val onStealWatchAd: () -> Unit = {},
    val onStealDismiss: () -> Unit = {},
    val onSecondChancePeels: () -> Unit = {},
    val onSecondChanceWatchAd: () -> Unit = {},
    val onPlayAgain: () -> Unit = {},
    val onGameOverHome: () -> Unit = {},
    val onKeepGoing: () -> Unit = {},
    val onAdSnackbarDismiss: () -> Unit = {},
)

/**
 * 06–12, 23d, 23g–i: header, Kiki's timer, the status pill, the board, the power-up bar; the
 * Steal sheet and the Leave dialog over it; 12 over the frozen board; 11 instead of the board.
 * Stateless: [state] + [timer] (read while drawing). [adMarker] draws the design canvas's ad
 * placement box in screenshot tests only.
 */
@Composable
fun PlayScreen(
    state: PlayUiState,
    timer: () -> TimerSnapshot,
    actions: PlayActions,
    modifier: Modifier = Modifier,
    adMarker: (@Composable () -> Unit)? = null,
) {
    val gameOver = state.gameOver
    Box(modifier.fillMaxSize()) {
        if (gameOver != null) {
            GameOverScreen(gameOver, state.outfit, actions, adShowing = state.adShowing)
        } else {
            BoardScreen(state, timer, actions, adMarker = adMarker)
            state.kikiDrops?.let { KikiDropsScreen(it, state.outfit, actions) }
        }
        if (state.adSnackbar) {
            TimedSnackbar(stringResource(R.string.ad_snackbar_no_ad), stringResource(R.string.ad_snackbar_ok), actions.onAdSnackbarDismiss)
        }
    }
}

@Composable
private fun BoardScreen(
    state: PlayUiState,
    timer: () -> TimerSnapshot,
    actions: PlayActions,
    modifier: Modifier = Modifier,
    adMarker: (@Composable () -> Unit)? = null,
) {
    val sizes = BananaTheme.sizes
    val spacing = BananaTheme.spacing
    val seconds = rememberSecondsFormat()
    Box(modifier.fillMaxSize().background(BananaColors.Jungle)) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        ) {
            Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars.union(WindowInsets(top = spacing.safeTop))))
            PlayTopBar(
                title = state.dailyHeader?.let {
                    pluralStringResource(R.plurals.play_daily_header, it.boards, it.board, it.boards)
                } ?: levelTitle(state.mode, state.n),
                lives = state.lives,
                maxLives = state.maxLives,
                livesDescription = pluralStringResource(R.plurals.play_cd_lives, state.lives, state.lives),
                pauseDescription = stringResource(R.string.play_cd_pause),
                lifeLostLabel = stringResource(R.string.play_life_lost),
                onPause = actions.onPause,
                lostLife = state.lostLife,
            )
            TimerBar(
                fraction = { timer().fraction },
                secondsLabel = { seconds(timer().tenthsLeft) },
                pose = state.kiki,
                low = { timer().low },
                caption = when (state.timerCaption) {
                    TimerCaption.Paused -> stringResource(R.string.ds_timer_paused)
                    TimerCaption.StartsWhenTheyHide -> stringResource(R.string.play_starts_when_hide)
                    null -> null
                },
                outfit = state.outfit,
                chewing = state.kikiChewing,
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = sizes.pillGap)
                    .defaultMinSize(minHeight = sizes.pillMinHeight),
            ) {
                state.pill?.let { Pill(it) }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth(),
            ) {
                val tileWords = rememberTileWords()
                BananaBoard(
                    tiles = state.tiles,
                    dealKey = state.dealKey,
                    onTileDown = actions.onTileDown,
                    tileDescription = tileWords,
                    colourBlind = state.colourBlind,
                    inputEnabled = state.inputEnabled,
                    fadeOut = state.levelClear != null,
                    transition = state.tileTransition,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = sizes.playFieldPaddingH),
                )
                state.levelClear?.let { clear ->
                    LevelClearBanner(
                        title = pluralStringResource(R.plurals.play_cleared, clear.n, clear.n),
                        next = when {
                            clear.next == null -> null
                            clear.nextIsKikisNumber -> stringResource(R.string.play_next_kiki, clear.next)
                            else -> stringResource(R.string.play_next, clear.next)
                        },
                    )
                }
            }
            val paused = state.leave != null
            // Daily Bunch: no power-ups, so no bar (the board takes the room).
            val stealBar = state.stealBar
            if (stealBar != null) {
                PowerUpBar(
                    title = stringResource(R.string.play_steal),
                    cost = state.stealCost,
                    state = stealBar,
                    usedLabel = stringResource(R.string.play_steal_used),
                    onClick = { if (!paused) actions.onStealBar() },
                    // 23d: the paused board has no power-up bar (spec); its space stays, so nothing moves.
                    modifier = Modifier
                        .padding(
                            start = sizes.powerUpPaddingH,
                            end = sizes.powerUpPaddingH,
                            top = sizes.playFieldToPowerUp,
                        )
                        .graphicsLayer { alpha = if (paused) HIDDEN else SHOWN }
                        .then(if (paused) Modifier.clearAndSetSemantics {} else Modifier),
                )
            }
            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars.union(WindowInsets(bottom = spacing.safeBottom))))
        }

        if (state.levelClear != null) FallingLeaves()

        val motion = BananaTheme.motion
        AnimatedVisibility(
            visible = state.stealSheet != null,
            enter = fadeIn(tween(motion.sheetScrim)),
            exit = fadeOut(tween(motion.sheetDrop)),
        ) { Scrim() }
        AnimatedVisibility(
            visible = state.stealSheet != null,
            enter = slideInVertically(tween(motion.sheetRise, easing = BananaMotion.emphasizedDecelerate)) { it },
            exit = slideOutVertically(tween(motion.sheetDrop)) { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            val sheet = state.stealSheet
            if (sheet != null) StealSheet(sheet, state.outfit, actions, adMarker, adShowing = state.adShowing)
        }
        state.leave?.let { LeaveRunDialog(it, actions) }
    }
}

@Composable
private fun levelTitle(mode: Mode, n: Int): String = when (mode) {
    Mode.BLITZ -> stringResource(R.string.play_level_blitz, n)
    Mode.REVERSE -> stringResource(R.string.play_level_reverse, n)
    else -> stringResource(R.string.play_level, n)
}

@Composable
private fun Pill(pill: PillUi) {
    val seconds = rememberDecimal()
    when (pill) {
        is PillUi.TapToStart ->
            StatusPill(stringResource(R.string.play_tap_to_start, pill.number), PillTone.Cream, pulse = true)
        is PillUi.Watch ->
            StatusPill(stringResource(R.string.play_watch, seconds(pill.tenths)), PillTone.Banana)
        is PillUi.WrongTap -> StatusPill(
            if (pill.lastLife) stringResource(R.string.play_wrong_last) else stringResource(R.string.play_wrong, pill.n),
            PillTone.Banana,
        )
        PillUi.TimeUp -> StatusPill(stringResource(R.string.play_time_up), PillTone.Banana)
    }
}

/** Tenths → "11.6" in the device's number format. */
@Composable
private fun rememberDecimal(): (Int) -> String {
    val format = remember {
        NumberFormat.getNumberInstance().apply {
            minimumFractionDigits = 1
            maximumFractionDigits = 1
        }
    }
    return remember(format) { { tenths -> format.format(tenths / TENTHS) } }
}

/** Tenths → "5.8 s". */
@Composable
private fun rememberSecondsFormat(): (Int) -> String {
    val decimal = rememberDecimal()
    val pattern = stringResource(R.string.play_seconds)
    return remember(decimal, pattern) { { tenths -> String.format(pattern, decimal(tenths)) } }
}

/** TalkBack words per tile; a hidden banana never says its number. */
@Composable
private fun rememberTileWords(): (BoardTile) -> String {
    val showing = stringResource(R.string.play_cd_tile_showing)
    val hidden = stringResource(R.string.play_cd_tile_hidden)
    val peeled = stringResource(R.string.play_cd_tile_peeled)
    val wrong = stringResource(R.string.play_cd_tile_wrong)
    val missed = stringResource(R.string.play_cd_tile_missed)
    return remember(showing, hidden, peeled, wrong, missed) {
        { t ->
            when (t.state) {
                TileState.Showing -> String.format(showing, t.number)
                TileState.Hidden -> hidden
                TileState.JustPeeled, TileState.Peeling, TileState.Peeled -> String.format(peeled, t.number)
                TileState.Wrong -> wrong
                TileState.Missed -> String.format(missed, t.number)
            }
        }
    }
}

/** 10: Kiki eating, title + body, "Kiki stops eating…", Use 2 peels, Watch an ad, Not now. */
@Composable
private fun StealSheet(
    sheet: StealSheetUi,
    outfit: KikiOutfit,
    actions: PlayActions,
    adMarker: (@Composable () -> Unit)?,
    adShowing: Boolean,
) {
    val sizes = BananaTheme.sizes
    val type = BananaTheme.type
    val decimal = rememberDecimal()
    val noRipple = remember { MutableInteractionSource() }
    SheetSurface(
        Modifier
            .fillMaxWidth()
            .clickable(interactionSource = noRipple, indication = null) {},
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(sizes.sheetGap),
            modifier = Modifier.padding(
                start = sizes.sheetPaddingH + BananaTheme.borders.thick,
                end = sizes.sheetPaddingH + BananaTheme.borders.thick,
                top = sizes.sheetPaddingTop,
            ),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(sizes.sheetGap),
            ) {
                KikiImage(KikiPose.Eating, Modifier.size(sizes.sheetKikiWidth, sizes.sheetKikiHeight), outfit, contentDescription = null)
                Column(verticalArrangement = Arrangement.spacedBy(sizes.sheetTitleGap)) {
                    Text(stringResource(R.string.play_steal), style = type.sheetTitle, color = BananaColors.Ink)
                    Text(
                        stringResource(R.string.play_steal_body, decimal(sheet.revealTenths)),
                        style = type.sheetBody,
                        color = BananaColors.Ink,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(sizes.infoRowGap),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = sizes.infoRowMinHeight)
                    .background(BananaColors.White, rounded(BananaTheme.radii.infoRow))
                    .padding(horizontal = sizes.infoRowPaddingH),
            ) {
                BananaIcon(R.drawable.ic_timer, tint = BananaColors.Ink, size = sizes.peelCoinPill)
                Text(stringResource(R.string.play_steal_kiki_waits), style = type.infoRow, color = BananaColors.Ink)
            }
            PrimaryButton(
                text = pluralStringResource(R.plurals.play_steal_use, sheet.cost, sheet.cost),
                subLabel = stringResource(R.string.play_you_have, sheet.balance),
                onClick = actions.onStealUsePeels,
                enabled = sheet.canPay,
                size = ButtonSize.Medium,
                modifier = Modifier.fillMaxWidth(),
            )
            SecondaryButton(
                title = stringResource(R.string.play_watch_ad),
                subLabel = (sheet.ad as? RewardedOffer.Ready)?.let {
                    pluralStringResource(R.plurals.play_ad_free, it.perDay, it.usedToday, it.perDay)
                } ?: rewardedUnavailableCaption(sheet.ad),
                onClick = actions.onStealWatchAd,
                state = when {
                    adShowing -> SecondaryButtonState.Loading
                    sheet.ad is RewardedOffer.Ready -> SecondaryButtonState.Default
                    else -> SecondaryButtonState.Cooldown
                },
                modifier = Modifier.fillMaxWidth(),
            )
            adMarker?.invoke()
            BananaTextButton(
                stringResource(R.string.play_not_now),
                actions.onStealDismiss,
                Modifier.align(Alignment.CenterHorizontally),
            )
        }
        // Spec 10: "Not now" ends 32 dp above the sheet's bottom = the 24 dp safe zone (or the
        // navigation bar) + 8.
        Spacer(Modifier.height(BananaTheme.spacing.s8))
        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars.union(WindowInsets(bottom = BananaTheme.spacing.safeBottom))))
    }
}

/** 23d: the board is covered (ink 70 %); title, body, Leave + Keep playing. */
@Composable
private fun LeaveRunDialog(leave: LeaveUi, actions: PlayActions) {
    val sizes = BananaTheme.sizes
    val type = BananaTheme.type
    val noRipple = remember { MutableInteractionSource() }
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(BananaTheme.scrim(overPlay = true))
            .clickable(interactionSource = noRipple, indication = null) {}
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .verticalScroll(rememberScrollState())
            .padding(start = sizes.dialogMarginH, end = sizes.dialogMarginH, top = sizes.playDialogTop),
    ) {
        DialogSurface {
            Column(
                verticalArrangement = Arrangement.spacedBy(sizes.dialogGap),
                // Spec 23d: 24 dp inside the 3 dp border (card 209 high, title at x51 y287).
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(sizes.dialogPadding + BananaTheme.borders.thick),
            ) {
                Text(
                    stringResource(if (leave.daily) R.string.daily_leave_title else R.string.play_leave_title),
                    style = type.dialogTitle,
                    color = BananaColors.Ink,
                )
                Text(
                    if (leave.daily) {
                        stringResource(R.string.daily_leave_body)
                    } else {
                        stringResource(R.string.play_leave_body, leave.level, leave.score)
                    },
                    style = type.dialogBody,
                    color = BananaColors.Ink,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(sizes.dialogButtonGap, Alignment.End),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    BananaTextButton(stringResource(R.string.play_leave), actions.onLeave)
                    PrimaryButton(
                        text = stringResource(R.string.play_keep_playing),
                        onClick = actions.onKeepPlaying,
                        size = ButtonSize.Small,
                    )
                }
            }
        }
    }
}

private const val TENTHS = 10.0
private const val HIDDEN = 0f
private const val SHOWN = 1f
