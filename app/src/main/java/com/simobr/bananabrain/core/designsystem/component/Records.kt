package com.simobr.bananabrain.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.simobr.bananabrain.core.designsystem.modifier.rounded
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaMotion
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import kotlinx.coroutines.delay

/*
 * Records pieces (16), from the spec and design/source (Screen 16).
 */

/** A white card of 16: 3 dp ink border, radius 20, padding 10 12. */
@Composable
fun RecordsCard(modifier: Modifier = Modifier, gap: Dp = BananaTheme.sizes.recordsChartGap, content: @Composable ColumnScope.() -> Unit) {
    val sizes = BananaTheme.sizes
    val border = BananaTheme.borders.thick
    val shape = rounded(BananaTheme.radii.card)
    Column(
        verticalArrangement = Arrangement.spacedBy(gap),
        modifier = modifier
            .fillMaxWidth()
            .background(BananaColors.White, shape)
            .border(border, BananaColors.Ink, shape)
            .padding(horizontal = sizes.recordsCardPaddingH + border, vertical = sizes.recordsCardPaddingV + border),
        content = content,
    )
}

/** One cell of "Best per mode": the number (Luckiest 28) over the mode (500 12). */
@Immutable
data class BestCell(val value: String, val label: String)

/** "Best per mode": brown label, then 4 equal columns 6 dp apart. */
@Composable
fun BestPerModeCard(title: String, cells: List<BestCell>, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    val type = BananaTheme.type
    RecordsCard(modifier, gap = sizes.recordsBestLabelGap) {
        Text(title, style = type.recordsLabel, color = BananaColors.KikiBrown)
        Row(horizontalArrangement = Arrangement.spacedBy(sizes.recordsBestGridGap), modifier = Modifier.fillMaxWidth()) {
            cells.forEach { cell ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(sizes.recordsBestCellGap),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        cell.value,
                        style = type.recordsBest,
                        color = BananaColors.Ink,
                        maxLines = 1,
                        modifier = Modifier.padding(top = sizes.recordsBestOptical),
                    )
                    Text(cell.label, style = type.recordsMode, color = BananaColors.Ink, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

/** Stat tile: banana, 3 dp ink border, radius 18, padding 8 12; label 600 13, value Luckiest 24. */
@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    val border = BananaTheme.borders.thick
    val shape = rounded(BananaTheme.radii.statTile)
    Column(
        modifier = modifier
            .background(BananaColors.Banana, shape)
            .border(border, BananaColors.Ink, shape)
            .padding(horizontal = sizes.recordsStatPaddingH + border, vertical = sizes.recordsStatPaddingV + border),
    ) {
        Text(label, style = BananaTheme.type.recordsLabel, color = BananaColors.Ink)
        Text(
            value,
            style = BananaTheme.type.recordsStat,
            color = BananaColors.Ink,
            // Wraps rather than "…" on a 320 dp phone ("12 · best 15"); the row's tiles grow together.
            modifier = Modifier.padding(top = sizes.recordsStatOptical),
        )
    }
}

/**
 * Histogram of 16: one bar per bin, 3 dp apart, in a 96 dp plot; the tallest bin is 90 dp, an
 * empty one 2 dp; bins from [pinkFrom] on are pink (beat Kiki), the rest jungle. Kiki's dashed
 * line runs through the middle of [kikiBin] with [kikiLabel] beside its top. Under it, the axis
 * labels. Bars grow from 0 (400 ms emphasized decelerate, 15 ms stagger) whenever [counts] change.
 */
@Composable
fun Histogram(
    counts: List<Int>,
    axisLabels: List<String>,
    pinkFrom: Int,
    kikiBin: Int,
    kikiLabel: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    val sizes = BananaTheme.sizes
    val motion = BananaTheme.motion
    val max = counts.maxOrNull()?.takeIf { it > 0 } ?: 1
    val grow = remember(counts) { counts.map { Animatable(if (motion.histogramGrow == 0) 1f else 0f) } }
    counts.indices.forEach { i ->
        LaunchedEffect(grow) {
            if (grow[i].value >= 1f) return@LaunchedEffect
            delay((i * motion.histogramStagger).toLong())
            grow[i].animateTo(1f, tween(motion.histogramGrow, easing = BananaMotion.emphasizedDecelerate))
        }
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(sizes.recordsChartGap),
        modifier = modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(sizes.histogramHeight)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(sizes.histogramBarGap),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.fillMaxWidth().fillMaxHeight(),
            ) {
                counts.forEachIndexed { i, count ->
                    val full = if (count == 0) sizes.histogramMinBar else maxOf(sizes.histogramMinBar, sizes.histogramMaxBar * (count.toFloat() / max))
                    Box(
                        Modifier
                            .weight(1f)
                            .height(full * grow[i].value)
                            .background(
                                if (i >= pinkFrom) BananaColors.PinkAction else BananaColors.Jungle,
                                RoundedCornerShape(topStart = BananaTheme.radii.histogramBar, topEnd = BananaTheme.radii.histogramBar),
                            ),
                    )
                }
            }
            // CSS: left = (kikiBin + .5) / bins of the plot, 2 dp dashed ink, full height.
            val lineX = maxWidth * ((kikiBin + HALF) / counts.size)
            val stroke = sizes.histogramKikiLine
            val dash = sizes.histogramKikiDash
            Canvas(Modifier.offset(x = lineX).width(stroke).fillMaxHeight()) {
                val x = size.width / 2
                drawLine(
                    color = BananaColors.Ink,
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = size.width,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash.toPx(), dash.toPx())),
                )
            }
            Text(
                kikiLabel,
                style = BananaTheme.type.recordsKikiLine,
                color = BananaColors.Ink,
                modifier = Modifier.offset(x = lineX + sizes.histogramKikiLabelStart, y = sizes.histogramKikiLabelTop),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(sizes.histogramBarGap), modifier = Modifier.fillMaxWidth()) {
            axisLabels.forEach {
                Text(
                    it,
                    style = BananaTheme.type.recordsAxis,
                    color = BananaColors.Ink,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private const val HALF = 0.5f
