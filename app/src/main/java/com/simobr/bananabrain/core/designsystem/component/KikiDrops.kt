package com.simobr.bananabrain.core.designsystem.component

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorNode
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.modifier.rounded
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaMotion
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme

/**
 * The yellow burst behind 12 and the share card (burst.xml, 800 dp), placed at ([x], [y]) from the
 * parent's top-left without taking space. Turns 360° per [BananaMotion.burstTurn] when [turning]
 * (still when motion is reduced).
 */
@Composable
fun Burst(x: Dp, y: Dp, modifier: Modifier = Modifier, turning: Boolean = true) {
    val sizes = BananaTheme.sizes
    val turn = BananaTheme.motion.burstTurn
    val angle = if (turning && turn > 0) {
        val transition = rememberInfiniteTransition(label = "burst")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = FULL_TURN,
            animationSpec = infiniteRepeatable(tween(turn, easing = BananaMotion.spinner), RepeatMode.Restart),
            label = "burstAngle",
        )
    } else {
        null
    }
    BananaArt(
        R.drawable.burst,
        modifier
            .layout { measurable, _ ->
                val side = sizes.burst.roundToPx()
                val placeable = measurable.measure(Constraints.fixed(side, side))
                layout(0, 0) { placeable.place(x.roundToPx(), y.roundToPx()) }
            }
            .graphicsLayer { rotationZ = angle?.value ?: 0f },
    )
}

/** "10 vs 9" (12 and 13a): outlined Luckiest numbers, pink for you, cream for Kiki, labels under them. */
@Composable
fun VsNumbers(
    you: String,
    kiki: String,
    vs: String,
    numberStyle: TextStyle,
    vsStyle: TextStyle,
    gap: Dp,
    vsBottom: Dp,
    modifier: Modifier = Modifier,
    youLabel: String? = null,
    kikiLabel: String? = null,
    youModifier: Modifier = Modifier,
) {
    val outline = BananaTheme.textOutlines.bigNumber
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
        modifier = modifier,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            OutlinedDisplayText(you, numberStyle, BananaColors.PinkAction, outline, youModifier)
            if (youLabel != null) Text(youLabel, style = BananaTheme.type.vsLabel, color = BananaColors.Ink)
        }
        Text(vs, style = vsStyle, color = BananaColors.Ink, modifier = Modifier.padding(bottom = vsBottom))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            OutlinedDisplayText(kiki, numberStyle, BananaColors.Cream, outline)
            if (kikiLabel != null) Text(kikiLabel, style = BananaTheme.type.vsLabel, color = BananaColors.Ink)
        }
    }
}

/** 12 "+5 🍌 first win in Endless": cream pill, 3 dp ink border, radius 16. */
@Composable
fun RewardPill(amount: String, text: String, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    val type = BananaTheme.type
    val shape = rounded(BananaTheme.radii.smallButton)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sizes.rewardPillGap),
        modifier = modifier
            .background(BananaColors.Cream, shape)
            .border(BananaTheme.borders.thick, BananaColors.Ink, shape)
            .padding(
                horizontal = sizes.rewardPillPaddingH + BananaTheme.borders.thick,
                vertical = sizes.rewardPillPaddingV + BananaTheme.borders.thick,
            ),
    ) {
        Text(amount, style = type.rewardPill, color = BananaColors.Ink)
        BananaArt(R.drawable.peel_coin, Modifier.size(sizes.rewardPillPeel))
        Text(text, style = type.rewardPill, color = BananaColors.Ink)
    }
}

/**
 * 12: shocked Kiki (in [outfit]) with his banana as a separate layer, so Kiki can spring up and
 * the banana can fall with transforms only. The art is untouched: the banana is the last group
 * of kiki_shocked[_outfit] (KikiArtSplitTest checks all seven looks); the two layers together
 * draw exactly the original drawable. [kikiScale] scales from his feet; [bananaY] moves the banana.
 */
@Composable
fun KikiDropsArt(
    outfit: KikiOutfit,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    kikiScale: () -> Float = { 1f },
    bananaY: () -> Float = { 0f },
) {
    val vector = ImageVector.vectorResource(kikiDrawable(KikiPose.Shocked, outfit))
    val parts = remember(vector) { vector.splitBanana() }
    val body = rememberVectorPainter(parts.body)
    val banana = rememberVectorPainter(parts.banana)
    Box(modifier.semantics { if (contentDescription != null) this.contentDescription = contentDescription }) {
        Image(
            body,
            contentDescription = null,
            modifier = Modifier.matchParentSize().graphicsLayer {
                val s = kikiScale()
                scaleX = s
                scaleY = s
                transformOrigin = FEET
            },
        )
        Image(banana, contentDescription = null, modifier = Modifier.matchParentSize().graphicsLayer { translationY = bananaY() })
    }
}

/** Kiki without his banana, and the banana alone, in the same viewport. */
data class KikiParts(val body: ImageVector, val banana: ImageVector)

/** Splits a kiki_shocked vector at its banana: the last group inside the top-level group. */
fun ImageVector.splitBanana(): KikiParts {
    val top = root.filterIsInstance<VectorGroup>().single()
    val bananaGroup = top.filterIsInstance<VectorGroup>().last()
    return KikiParts(
        body = rebuild { it !== bananaGroup },
        banana = rebuild { it === bananaGroup },
    )
}

/** A copy of this vector keeping only the top-level group's children that pass [keep]. */
private fun ImageVector.rebuild(keep: (VectorNode) -> Boolean): ImageVector {
    val builder = ImageVector.Builder(
        name = name,
        defaultWidth = defaultWidth,
        defaultHeight = defaultHeight,
        viewportWidth = viewportWidth,
        viewportHeight = viewportHeight,
        tintColor = tintColor,
        tintBlendMode = tintBlendMode,
        autoMirror = autoMirror,
    )
    root.forEach { builder.add(it, keep) }
    return builder.build()
}

private fun ImageVector.Builder.add(node: VectorNode, keep: ((VectorNode) -> Boolean)?) {
    when (node) {
        is VectorGroup -> {
            addGroup(
                name = node.name,
                rotate = node.rotation,
                pivotX = node.pivotX,
                pivotY = node.pivotY,
                scaleX = node.scaleX,
                scaleY = node.scaleY,
                translationX = node.translationX,
                translationY = node.translationY,
                clipPathData = node.clipPathData,
            )
            node.forEach { child -> if (keep == null || keep(child)) add(child, null) }
            clearGroup()
        }
        is VectorPath -> addPath(
            pathData = node.pathData,
            pathFillType = node.pathFillType,
            name = node.name,
            fill = node.fill,
            fillAlpha = node.fillAlpha,
            stroke = node.stroke,
            strokeAlpha = node.strokeAlpha,
            strokeLineWidth = node.strokeLineWidth,
            strokeLineCap = node.strokeLineCap,
            strokeLineJoin = node.strokeLineJoin,
            strokeLineMiter = node.strokeLineMiter,
            trimPathStart = node.trimPathStart,
            trimPathEnd = node.trimPathEnd,
            trimPathOffset = node.trimPathOffset,
        )
    }
}

private const val FULL_TURN = 360f
private val FEET = TransformOrigin(0.5f, 1f)
