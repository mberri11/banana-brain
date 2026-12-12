package com.simobr.bananabrain.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.simobr.bananabrain.core.designsystem.modifier.dashedBorder
import com.simobr.bananabrain.core.designsystem.modifier.rounded
import com.simobr.bananabrain.core.designsystem.theme.BananaAlpha
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme

/**
 * Kiki's speech bubble: white, 3 dp ink border, radius 20, 600 17 centred. CSS content-box: the
 * text is at most 270 dp wide, inside 8 / 16 dp padding and the border (05a: one line, 289 wide).
 * [large]: 01's bubble (600 18, 10 / 16 dp padding, at most 240 wide).
 */
@Composable
fun SpeechBubble(text: String, modifier: Modifier = Modifier, large: Boolean = false) {
    val sizes = BananaTheme.sizes
    val border = BananaTheme.borders.thick
    val shape = rounded(BananaTheme.radii.card)
    // 01's bubble: 600 18, padding 10 16, at most 240 wide.
    val paddingV = if (large) sizes.onboardBubblePaddingV else sizes.bubblePaddingV
    val maxWidth = if (large) sizes.onboardBubbleMaxWidth else sizes.bubbleMaxWidth
    Text(
        text = text,
        style = if (large) BananaTheme.type.onboardBubble else BananaTheme.type.bubble,
        color = BananaColors.Ink,
        textAlign = TextAlign.Center,
        modifier = modifier
            .background(BananaColors.White, shape)
            .border(border, BananaColors.Ink, shape)
            .padding(horizontal = sizes.bubblePaddingH + border, vertical = paddingV + border)
            .widthIn(max = maxWidth),
    )
}

/**
 * Snackbar: ink, radius 8, min height 48, cream message, banana action. The board's soft
 * "M3 level 3" drop shadow is left out: no blurred shadows anywhere (TOKENS.md, P02 rule).
 */
@Composable
fun BananaSnackbar(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val sizes = BananaTheme.sizes
    val type = BananaTheme.type
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sizes.snackbarGap),
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = sizes.snackbarMinHeight)
            .background(BananaColors.Ink, rounded(BananaTheme.radii.snackbar))
            .padding(
                start = sizes.snackbarPaddingStart,
                end = sizes.snackbarPaddingEnd,
                top = sizes.snackbarPaddingV,
                bottom = sizes.snackbarPaddingV,
            ),
    ) {
        Text(message, style = type.snackbar, color = BananaColors.Cream, modifier = Modifier.weight(1f))
        if (actionLabel != null && onAction != null) {
            Text(
                actionLabel,
                style = type.snackbarAction,
                color = BananaColors.Banana,
                modifier = Modifier
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = sizes.snackbarActionPaddingH, vertical = sizes.snackbarActionPaddingV),
            )
        }
    }
}

/**
 * Ad placeholder: dashed pink = any ad placement. Marks where Google draws an ad in design
 * frames and screenshot tests; never drawn over a real ad.
 */
@Composable
fun AdPlaceholder(
    label: String,
    modifier: Modifier = Modifier,
    caption: String? = null,
) {
    val sizes = BananaTheme.sizes
    val shape = rounded(BananaTheme.radii.pill)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(sizes.adPlaceholderGap, Alignment.CenterVertically),
        modifier = modifier
            .defaultMinSize(minHeight = sizes.adPlaceholderMinHeight)
            .clip(shape)
            .diagonalStripes(
                strong = BananaColors.PinkAction.copy(alpha = BananaAlpha.adStripeStrong),
                weak = BananaColors.PinkAction.copy(alpha = BananaAlpha.adStripeWeak),
            )
            .dashedBorder(BananaTheme.borders.thick, BananaColors.PinkAction, shape)
            // CSS border-box: 8 dp padding inside the 3 dp dashed border (spec 10: box 74 high).
            .padding(sizes.adPlaceholderPadding + BananaTheme.borders.thick),
    ) {
        Text(label, style = BananaTheme.type.adLabel, color = BananaColors.ErrorInk, textAlign = TextAlign.Center)
        if (caption != null) {
            Text(caption, style = BananaTheme.type.adCaption, color = BananaColors.Ink, textAlign = TextAlign.Center)
        }
    }
}

/** CSS repeating-linear-gradient(45deg, strong 0 10px, weak 10px 20px). */
private fun Modifier.diagonalStripes(strong: Color, weak: Color): Modifier = drawBehind {
    val band = BananaTheme.sizes.adStripe.toPx()
    drawRect(weak)
    clipRect {
        // 45deg points up-right, so colour is constant along x − y = c: bands run down-right.
        val step = band * SQRT2 * 2f
        val reach = size.width + size.height
        var c = -reach
        while (c < size.width) {
            val path = Path().apply {
                moveTo(c, 0f)
                lineTo(c + band * SQRT2, 0f)
                lineTo(c + band * SQRT2 + reach, reach)
                lineTo(c + reach, reach)
                close()
            }
            drawPath(path, strong)
            c += step
        }
    }
}

private const val SQRT2 = 1.4142135f
