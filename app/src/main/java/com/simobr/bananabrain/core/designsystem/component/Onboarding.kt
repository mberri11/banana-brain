package com.simobr.bananabrain.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.modifier.rounded
import com.simobr.bananabrain.core.designsystem.theme.BananaAlpha
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaMotion
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme

/** 01 page dots: the current page 24 × 8, the others 8 × 8 at 30 %, ink, radius 4, 8 apart. */
@Composable
fun PageDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    Row(horizontalArrangement = Arrangement.spacedBy(sizes.pageDotGap), modifier = modifier) {
        repeat(count) { i ->
            val on = i == current
            Box(
                Modifier
                    .size(if (on) sizes.pageDotCurrent else sizes.pageDot, sizes.pageDot)
                    .graphicsLayer { alpha = if (on) 1f else BananaAlpha.pageDotInactive }
                    .background(BananaColors.Ink, rounded(sizes.pageDot / 2)),
            )
        }
    }
}

/** 02 header: "How to play" (Luckiest 24, cream) and Skip (600 16, cream), 48 dp high. */
@Composable
fun TutorialTopBar(title: String, skip: String, onSkip: () -> Unit, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier.fillMaxWidth().defaultMinSize(minHeight = sizes.textButtonMinHeight),
    ) {
        Text(
            title,
            style = BananaTheme.type.tutorialTitle,
            color = BananaColors.Cream,
            modifier = Modifier
                .weight(1f, fill = false)
                .padding(top = sizes.tutorialTitleOptical)
                .semantics { heading() },
        )
        SkipButton(skip, onSkip, BananaColors.Cream, sizes.tutorialSkipPaddingH)
    }
}

/** Skip: 600 16, 48 dp high; ink on 01, cream on 02. */
@Composable
fun SkipButton(text: String, onClick: () -> Unit, color: Color, paddingH: Dp, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minWidth = BananaTheme.spacing.touchMin, minHeight = BananaTheme.sizes.textButtonMinHeight)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = paddingH),
    ) {
        Text(text, style = BananaTheme.type.textButton, color = color)
    }
}

/**
 * 02 coach card: cream, 3 dp ink border, radius 20, padding 12 16 inside the border, 600 17 ink.
 * A new line cross-fades in 150 ms.
 */
@Composable
fun CoachCard(text: String, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    val border = BananaTheme.borders.thick
    val shape = rounded(BananaTheme.radii.card)
    Box(
        modifier
            .fillMaxWidth()
            .background(BananaColors.Cream, shape)
            .border(border, BananaColors.Ink, shape)
            .padding(horizontal = sizes.coachPaddingH + border, vertical = sizes.coachPaddingV + border),
    ) {
        Crossfade(text, animationSpec = tween(BananaTheme.motion.coachFade), label = "coach") {
            Text(it, style = BananaTheme.type.coach, color = BananaColors.Ink, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** 02 Kiki's tip under the board: Kiki 72 × 83 in [pose], 10 dp, the line (500 15, cream). */
@Composable
fun KikiTip(text: String, pose: KikiPose, outfit: KikiOutfit, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sizes.tipGap),
        modifier = modifier.fillMaxWidth(),
    ) {
        KikiImage(pose, Modifier.size(sizes.tipKikiWidth, sizes.tipKikiHeight), outfit = outfit, contentDescription = null)
        Text(text, style = BananaTheme.type.tutorialTip, color = BananaColors.Cream, modifier = Modifier.weight(1f))
    }
}

/**
 * The hint ring around a tile (drawn in the board's slot box, under the tile): 64 dp inside a
 * 3 dp banana border. [pulse] (02a): scale 1 → 1.25 and alpha .7 → 0, 900 ms standard, looping;
 * otherwise still at [alpha] (02b, after 4 s without a tap).
 */
@Composable
fun BoxScope.HintRing(pulse: Boolean, alpha: Float) {
    val motion = BananaTheme.motion
    val moving = pulse && motion.hintRingPulse > 0
    val t = if (moving) {
        val transition = rememberInfiniteTransition(label = "ring")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(motion.hintRingPulse, easing = BananaMotion.standard), RepeatMode.Restart),
            label = "ringPulse",
        ).value
    } else {
        0f
    }
    Box(
        Modifier
            .align(Alignment.Center)
            .requiredSize(BananaTheme.sizes.hintRing)
            .graphicsLayer {
                val scale = 1f + (motion.hintRingPulseScale - 1f) * t
                scaleX = scale
                scaleY = scale
                this.alpha = alpha * (1f - t)
            }
            .border(BananaTheme.borders.thick, BananaColors.Banana, CircleShape),
    )
}

/** 02a finger on 1 (drawn in the board's slot box, over the tile): 42 × 56 at (30, 34), bobbing 6 dp, 700 ms. */
@Composable
fun BoxScope.FingerHint() {
    val sizes = BananaTheme.sizes
    val motion = BananaTheme.motion
    val bob = if (motion.fingerBob > 0) {
        val transition = rememberInfiniteTransition(label = "finger")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(motion.fingerBob, easing = BananaMotion.easeInOut), RepeatMode.Reverse),
            label = "fingerBob",
        ).value
    } else {
        0f
    }
    BananaArt(
        R.drawable.finger,
        Modifier
            .align(Alignment.TopStart)
            .offset(x = sizes.fingerX, y = sizes.fingerY)
            .requiredSize(sizes.fingerWidth, sizes.fingerHeight)
            .graphicsLayer { translationY = sizes.fingerBob.toPx() * bob },
    )
}

/**
 * 03 row: a 44 dp banana tile (radius 12, 2 dp ink border) holding a 24 dp ink icon, and the
 * row's text 14 dp to its right (Fredoka 400 16/22.4).
 */
@Composable
fun ExplainerRow(@DrawableRes icon: Int, text: String, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    val shape = rounded(BananaTheme.radii.chip)
    Row(horizontalArrangement = Arrangement.spacedBy(sizes.explainerIconGap), modifier = modifier.fillMaxWidth()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(sizes.explainerIconBox)
                .background(BananaColors.Banana, shape)
                .border(BananaTheme.borders.thin, BananaColors.Ink, shape),
        ) {
            BananaIcon(icon, tint = BananaColors.Ink, size = sizes.explainerIcon)
        }
        Text(text, style = BananaTheme.type.explainerRow, color = BananaColors.Ink, modifier = Modifier.weight(1f))
    }
}
