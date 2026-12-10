package com.simobr.bananabrain.core.designsystem.component

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.style.TextAlign
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.TextOutline

/**
 * Display text drawn like the design's CSS: a solid ink drop shadow (fill + stroke moved down
 * [TextOutline.shadowY], no blur), then the [color] fill, then the ink stroke centred on the glyph
 * edge over the fill (`-webkit-text-stroke`). One text layout; the three layers are drawn from it.
 * The shadow does not take layout space (CSS `text-shadow` does not either).
 */
@Composable
fun OutlinedDisplayText(
    text: String,
    style: TextStyle,
    color: Color,
    outline: TextOutline,
    modifier: Modifier = Modifier,
    outlineColor: Color = BananaColors.Ink,
    textAlign: TextAlign? = null,
) {
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    Text(
        text = text,
        style = style,
        color = color,
        textAlign = textAlign,
        onTextLayout = { layout = it },
        modifier = modifier.drawWithContent {
            val l = layout
            if (l == null) {
                drawContent()
                return@drawWithContent
            }
            val stroke = Stroke(width = outline.stroke.toPx())
            val shadow = Offset(0f, outline.shadowY.toPx())
            drawText(l, color = outlineColor, topLeft = shadow, drawStyle = Fill)
            drawText(l, color = outlineColor, topLeft = shadow, drawStyle = stroke)
            drawContent()
            drawText(l, color = outlineColor, drawStyle = stroke)
        },
    )
}
