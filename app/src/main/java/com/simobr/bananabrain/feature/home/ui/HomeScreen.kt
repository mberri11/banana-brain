package com.simobr.bananabrain.feature.home.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.component.BananaIconButton
import com.simobr.bananabrain.core.designsystem.component.BestCard
import com.simobr.bananabrain.core.designsystem.component.DailyBadge
import com.simobr.bananabrain.core.designsystem.component.KikiImage
import com.simobr.bananabrain.core.designsystem.component.KikiPose
import com.simobr.bananabrain.core.designsystem.component.ModeChip
import com.simobr.bananabrain.core.designsystem.component.ModeChipState
import com.simobr.bananabrain.core.designsystem.component.PeelsChip
import com.simobr.bananabrain.core.designsystem.component.PrimaryButton
import com.simobr.bananabrain.core.designsystem.component.SpeechBubble
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaMotion
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.stats.KikiMood
import com.simobr.bananabrain.feature.home.state.ChipLook
import com.simobr.bananabrain.feature.home.state.HomeUiState
import com.simobr.bananabrain.feature.home.state.ModeChipUi

/** What Home's buttons do. */
class HomeActions(
    val onPeel: () -> Unit = {},
    val onChip: (Mode) -> Unit = {},
    val onPeels: () -> Unit = {},
    val onSettings: () -> Unit = {},
)

/**
 * 05a / 05b / 23c Home, the Play tab: settings + peels chip; Kiki's bubble; Kiki (mood pose, the
 * equipped outfit, idle bob); "Your best · Kiki 9"; PEEL!; the mode chips; the tabs ([bottomBar]).
 * 23j: no fixed widths; the chips wrap; Kiki takes what height is left (up to 200 × 230) on small
 * phones and at font 1.3×, where the best card wraps and PEEL! grows (min 72).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(state: HomeUiState, actions: HomeActions, bottomBar: @Composable () -> Unit) {
    val sizes = BananaTheme.sizes
    Column(
        Modifier
            .fillMaxSize()
            .background(BananaColors.Banana),
    ) {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars.union(WindowInsets(top = BananaTheme.spacing.safeTop))))
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = sizes.homePaddingH),
        ) {
            TopRow(state.balance, actions)
            Spacer(Modifier.height(sizes.homeGapSmall))
            Bubble(state)
            Kiki(state)
            Spacer(Modifier.height(sizes.homeGapSmall))
            BestCard(
                best = stringResource(R.string.home_your_best, state.best?.toString() ?: stringResource(R.string.home_best_none)),
                kiki = stringResource(R.string.home_kiki, state.kikiLine),
            )
            Spacer(Modifier.height(sizes.homeGapLarge))
            PrimaryButton(
                text = stringResource(R.string.btn_peel),
                onClick = actions.onPeel,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(sizes.homeGapLarge))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(sizes.homeChipGap),
                verticalArrangement = Arrangement.spacedBy(sizes.homeChipGap),
                modifier = Modifier.fillMaxWidth(),
            ) {
                state.chips.forEach { chip -> HomeModeChip(chip, state.streak, actions.onChip) }
            }
            Spacer(Modifier.height(sizes.homeGapLarge))
        }
        bottomBar()
    }
}

@Composable
private fun TopRow(balance: Int, actions: HomeActions) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = BananaTheme.sizes.homeTopRowMinHeight),
    ) {
        BananaIconButton(R.drawable.ic_settings, stringResource(R.string.cd_settings), onClick = actions.onSettings)
        PeelsChip(balance, pluralStringResource(R.plurals.cd_peels, balance, balance), onClick = actions.onPeels)
    }
}

/** Kiki's bubble, centred: pops in (220 ms overshoot) each time Home shows; cross-fades 200 ms on a mood change. */
@Composable
private fun Bubble(state: HomeUiState) {
    val motion = BananaTheme.motion
    val pop = remember { Animatable(if (motion.homeBubblePop == 0) 1f else 0f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, tween(motion.homeBubblePop, easing = BananaMotion.overshoot)) }
    Crossfade(targetState = bubbleText(state), animationSpec = tween(motion.homeMoodFade), label = "bubble", modifier = Modifier.fillMaxWidth()) { text ->
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            SpeechBubble(
                text,
                Modifier.graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                },
            )
        }
    }
}

/**
 * Kiki in the mood's pose and the equipped outfit, start-aligned: 200 × 230 when there is room,
 * smaller when there is not (weight, aspect kept). Idle bob 2 dp, 1600 ms; mood swap cross-fades.
 */
@Composable
private fun ColumnScope.Kiki(state: HomeUiState) {
    val sizes = BananaTheme.sizes
    val motion = BananaTheme.motion
    val bob = if (motion.homeBob == 0) {
        0f
    } else {
        val t by rememberInfiniteTransition(label = "bob").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(motion.homeBob / 2, easing = BananaMotion.standard), RepeatMode.Reverse),
            label = "bobY",
        )
        t
    }
    val pose = when (state.mood) {
        KikiMood.FirstTime, KikiMood.Taunt -> KikiPose.Taunt
        KikiMood.Tied -> KikiPose.Nervous
        KikiMood.Grumpy -> KikiPose.Grumpy
    }
    Crossfade(
        targetState = pose,
        animationSpec = tween(motion.homeMoodFade),
        label = "kiki",
        modifier = Modifier
            .weight(1f, fill = false)
            .heightIn(max = sizes.homeKikiHeight)
            .aspectRatio(sizes.homeKikiWidth / sizes.homeKikiHeight, matchHeightConstraintsFirst = true),
    ) { p ->
        KikiImage(
            p,
            Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = -bob * sizes.homeKikiBob.toPx() },
            state.outfit,
            contentDescription = null,
        )
    }
}

@Composable
private fun bubbleText(state: HomeUiState): String = when (state.mood) {
    KikiMood.FirstTime -> stringResource(R.string.home_bubble_first, state.kikiLine)
    KikiMood.Taunt -> {
        val words = stringArrayResource(R.array.home_number_words)
        val best = state.best ?: 0
        stringResource(R.string.home_bubble_taunt, words.getOrNull(best) ?: best.toString())
    }
    KikiMood.Tied -> stringResource(R.string.home_bubble_tied)
    KikiMood.Grumpy -> stringResource(R.string.home_bubble_grumpy)
}

@Composable
private fun HomeModeChip(chip: ModeChipUi, streak: Int, onChip: (Mode) -> Unit) {
    val name = modeName(chip.mode)
    val state = when (chip.look) {
        ChipLook.Selected -> ModeChipState.Selected
        ChipLook.Default -> ModeChipState.Default
        ChipLook.Locked -> ModeChipState.Locked
    }
    val text = if (chip.look == ChipLook.Locked && chip.cost != null) stringResource(R.string.home_mode_locked, name, chip.cost) else name
    val description = when {
        chip.look == ChipLook.Locked && chip.cost != null -> pluralStringResource(R.plurals.home_cd_locked, chip.cost, name, chip.cost)
        chip.mode == Mode.DAILY && streak > 0 -> pluralStringResource(R.plurals.home_cd_daily_streak, streak, name, streak)
        else -> null
    }
    ModeChip(
        text = text,
        state = state,
        onClick = { onChip(chip.mode) },
        modifier = if (description != null) Modifier.semantics { contentDescription = description } else Modifier,
        // Unlocked and not selected: the mode's own icon (05b "Blitz"); Daily and Endless: none / check.
        leadingIcon = when {
            chip.look != ChipLook.Default -> null
            chip.mode == Mode.BLITZ -> R.drawable.ic_blitz
            chip.mode == Mode.REVERSE -> R.drawable.ic_reverse
            else -> null
        },
        trailing = if (chip.mode == Mode.DAILY) {
            {
                if (streak > 0) DailyBadge(streak.toString(), withFlame = true) else DailyBadge(stringResource(R.string.home_daily_new), withFlame = false)
            }
        } else {
            null
        },
    )
}

@Composable
private fun modeName(mode: Mode): String = stringResource(
    when (mode) {
        Mode.ENDLESS -> R.string.mode_endless
        Mode.DAILY -> R.string.mode_daily
        Mode.BLITZ -> R.string.mode_blitz
        Mode.REVERSE -> R.string.mode_reverse
    },
)
