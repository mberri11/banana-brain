package com.simobr.bananabrain.core.designsystem.component

import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import com.simobr.bananabrain.core.designsystem.modifier.dashedBorder
import com.simobr.bananabrain.core.designsystem.modifier.rounded
import com.simobr.bananabrain.core.designsystem.theme.BananaAlpha
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaMotion
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import kotlinx.coroutines.delay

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
 * A snackbar at the bottom of a full-size Box (12 dp in, above the navigation bar) that goes away
 * after 4 s ([BananaMotion.SNACKBAR_MS]) or on its action. 23a: "No ad right now, try again later" · OK.
 */
@Composable
fun BoxScope.TimedSnackbar(message: String, actionLabel: String, onDismiss: () -> Unit) {
    val dismiss by rememberUpdatedState(onDismiss)
    LaunchedEffect(message) {
        delay(BananaMotion.SNACKBAR_MS)
        dismiss()
    }
    BananaSnackbar(
        message,
        Modifier
            .align(Alignment.BottomCenter)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .padding(BananaTheme.spacing.s12),
        actionLabel = actionLabel,
        onAction = onDismiss,
    )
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

/**
 * Design canvas only (screenshot tests of 11c and 23f): where Google draws a full-screen ad. Ink
 * scrim (72 %); a cream card 20 dp in from every edge, pink border; label + note in the middle.
 */
@Composable
fun FullScreenAdPlaceholder(label: String, note: AnnotatedString, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    val shape = rounded(BananaTheme.radii.pill)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(BananaColors.Ink.copy(alpha = BananaAlpha.adCanvasScrim))
            .padding(sizes.adCanvasInset)
            .background(BananaColors.Cream, shape)
            .dashedBorder(BananaTheme.borders.thick, BananaColors.PinkAction, shape)
            .padding(sizes.adCanvasNotePadding),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(sizes.adCanvasLabelGap)) {
            Text(label, style = BananaTheme.type.adLabel, color = BananaColors.ErrorInk, textAlign = TextAlign.Center)
            Text(note, style = BananaTheme.type.adCanvasNote, color = BananaColors.Ink, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

/**
 * Design canvas only (screenshot test of 04): Google's UMP form over 03. Ink scrim (55 %); a
 * white card with a pink border; label, note, skeleton lines and three button shapes. The real
 * form is drawn by the UMP SDK: never this.
 */
@Composable
fun ConsentFormPlaceholder(label: String, note: String, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    val shape = rounded(BananaTheme.radii.chip)
    Box(modifier.fillMaxSize().background(BananaTheme.scrim())) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = sizes.consentFormInsetH, end = sizes.consentFormInsetH, top = sizes.consentFormTop, bottom = sizes.consentFormBottom)
                .background(BananaColors.White, shape)
                .dashedBorder(BananaTheme.borders.thick, BananaColors.PinkAction, shape)
                .padding(sizes.consentFormPadding + BananaTheme.borders.thick),
        ) {
            Text(label, style = BananaTheme.type.adLabel, color = BananaColors.ErrorInk)
            Text(note, style = BananaTheme.type.adCanvasNote, color = BananaColors.Ink, modifier = Modifier.padding(top = sizes.consentNoteTop))
            Column(verticalArrangement = Arrangement.spacedBy(sizes.consentLineGap), modifier = Modifier.padding(top = sizes.consentLinesTop)) {
                sizes.consentLineWidths.forEachIndexed { i, w ->
                    Box(
                        Modifier
                            .fillMaxWidth(w)
                            .height(if (i == 0) sizes.consentLineFirst else sizes.consentLine)
                            .background(if (i == 0) BananaColors.Divider else BananaColors.Muted, rounded(sizes.consentLineRadius)),
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            val button = rounded(sizes.consentButtonRadius)
            Column(verticalArrangement = Arrangement.spacedBy(sizes.consentButtonGap)) {
                repeat(2) { Box(Modifier.fillMaxWidth().height(sizes.consentButton).background(BananaColors.Divider, button)) }
                Box(Modifier.fillMaxWidth().height(sizes.consentButtonOutlined).border(BananaTheme.borders.thin, BananaColors.Divider, button))
            }
        }
    }
}

/**
 * 16: the one banner's slot. 0 height (no empty box) until [visible]; then [content] slides in
 * ([BananaMotion.bannerIn]) inside [modifier] (the slot's padding).
 */
@Composable
fun BannerSlot(visible: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(tween(BananaTheme.motion.bannerIn), expandFrom = Alignment.Top),
        exit = ExitTransition.None,
    ) {
        Box(modifier) { content() }
    }
}
