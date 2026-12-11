package com.simobr.bananabrain.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.modifier.ChunkySurface
import com.simobr.bananabrain.core.designsystem.modifier.rounded
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme

/**
 * 11 score card (cream, 3 dp ink border, radius 24): "Score" + the big number on the left; on the
 * right [badge] (11b), "Best 8 · Kiki 9" and "Endless · 1 min 48 s", end-aligned and centred.
 */
@Composable
fun ScoreCard(
    label: String,
    score: String,
    best: String,
    meta: String,
    modifier: Modifier = Modifier,
    badge: (@Composable () -> Unit)? = null,
) {
    val sizes = BananaTheme.sizes
    val type = BananaTheme.type
    val shape = rounded(BananaTheme.radii.gameCard)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sizes.scoreCardGap),
        modifier = modifier
            .fillMaxWidth()
            .background(BananaColors.Cream, shape)
            .border(BananaTheme.borders.thick, BananaColors.Ink, shape)
            // CSS border-box: 14 / 16 dp inside the 3 dp border.
            .padding(
                horizontal = sizes.scoreCardPaddingH + BananaTheme.borders.thick,
                vertical = sizes.scoreCardPaddingV + BananaTheme.borders.thick,
            ),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(sizes.scoreLabelGap)) {
            Text(label, style = type.scoreLabel, color = BananaColors.KikiBrown)
            Text(score, style = type.scoreNumber, color = BananaColors.Ink, modifier = Modifier.padding(top = sizes.scoreNumberTop))
        }
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(sizes.scoreRightGap),
            modifier = Modifier.weight(1f),
        ) {
            badge?.invoke()
            Text(best, style = type.scoreBest, color = BananaColors.Ink, textAlign = TextAlign.End)
            Text(meta, style = type.scoreMeta, color = BananaColors.KikiBrown, textAlign = TextAlign.End)
        }
    }
}

/** 11b "★ New best · +1 🍌": pink, 2 dp ink border, radius 12. */
@Composable
fun NewBestBadge(text: String, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    val shape = rounded(BananaTheme.radii.chip)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sizes.badgeGap),
        modifier = modifier
            .background(BananaColors.PinkAction, shape)
            .border(BananaTheme.borders.thin, BananaColors.Ink, shape)
            .padding(horizontal = sizes.badgePaddingH + BananaTheme.borders.thin, vertical = sizes.badgePaddingV + BananaTheme.borders.thin),
    ) {
        BananaIcon(R.drawable.ic_star, tint = BananaColors.Ink, size = sizes.badgeStar)
        Text(text, style = BananaTheme.type.newBestBadge, color = BananaColors.Ink)
        BananaArt(R.drawable.peel_coin, Modifier.size(sizes.badgePeel))
    }
}

/** One payment option on the Second chance card. */
data class SecondChanceOption(
    val label: String,
    val onClick: () -> Unit,
    val enabled: Boolean,
    /** Under the label when the option cannot be used ("No ad right now", 23a). */
    val subLabel: String? = null,
)

/**
 * 11a Second chance card (banana yellow, 3 dp ink border, radius 24): heart icon, title, body,
 * then "3 peels" (pink, peel coin) and "Watch ad" (white, ad icon) side by side.
 */
@Composable
fun SecondChanceCard(
    title: String,
    body: String,
    peels: SecondChanceOption,
    ad: SecondChanceOption,
    modifier: Modifier = Modifier,
) {
    val sizes = BananaTheme.sizes
    val type = BananaTheme.type
    val shape = rounded(BananaTheme.radii.gameCard)
    Column(
        verticalArrangement = Arrangement.spacedBy(sizes.secondChanceGap),
        modifier = modifier
            .fillMaxWidth()
            .background(BananaColors.Banana, shape)
            .border(BananaTheme.borders.thick, BananaColors.Ink, shape)
            .padding(
                horizontal = sizes.secondChancePaddingH + BananaTheme.borders.thick,
                vertical = sizes.secondChancePaddingV + BananaTheme.borders.thick,
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(sizes.secondChanceGap),
        ) {
            BananaIcon(R.drawable.ic_second, tint = BananaColors.Ink, size = sizes.secondChanceIcon)
            Column {
                Text(title, style = type.secondChanceTitle, color = BananaColors.Ink)
                Text(body, style = type.secondChanceBody, color = BananaColors.Ink)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(sizes.secondChanceGap)) {
            OptionButton(peels, fill = BananaColors.PinkAction, art = R.drawable.peel_coin, icon = null, modifier = Modifier.weight(1f))
            OptionButton(ad, fill = BananaColors.White, art = null, icon = R.drawable.ic_ad, modifier = Modifier.weight(1f))
        }
    }
}

/**
 * Small chunky option (11a): radius 16, 3 dp ink border, 4 dp ink offset, 54 dp high with the
 * border; Fredoka 700 16 with a 22 dp coin or icon. Disabled = the board's disabled colours, flat.
 */
@Composable
fun OptionButton(
    option: SecondChanceOption,
    fill: Color,
    @DrawableRes art: Int?,
    @DrawableRes icon: Int?,
    modifier: Modifier = Modifier,
) {
    val sizes = BananaTheme.sizes
    val type = BananaTheme.type
    val content = if (option.enabled) BananaColors.Ink else BananaColors.DisabledText
    ChunkySurface(
        shape = rounded(BananaTheme.radii.smallButton),
        fill = if (option.enabled) fill else BananaColors.DisabledFill,
        borderColor = if (option.enabled) BananaColors.Ink else BananaColors.DisabledBorder,
        shadow = if (option.enabled) BananaTheme.elevation.small else BananaTheme.elevation.flat,
        onClick = option.onClick,
        enabled = option.enabled,
        modifier = modifier.defaultMinSize(minHeight = sizes.optionButtonMinHeight),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(sizes.buttonLabelGap),
            modifier = Modifier.padding(BananaTheme.borders.thick),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(sizes.optionButtonGap),
            ) {
                if (art != null) BananaArt(art, Modifier.size(sizes.optionButtonIcon))
                if (icon != null) BananaIcon(icon, tint = content, size = sizes.optionButtonIcon)
                Text(option.label, style = type.optionButton, color = content)
            }
            if (option.subLabel != null) {
                Text(option.subLabel, style = type.buttonSubLabel, color = content, textAlign = TextAlign.Center)
            }
        }
    }
}

/** 11b "Second chance already used this run." (cream on green, centred). */
@Composable
fun UsedLine(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = BananaTheme.type.usedLine,
        color = BananaColors.Cream,
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth(),
    )
}
