package com.simobr.bananabrain.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.modifier.rounded
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme

/*
 * Home pieces (05a / 05b / 23c), from the specs and design/source (Screens 05, 23c).
 */

/**
 * "Your best 8 · Kiki 9": cream, 3 dp ink border, radius 20, padding 10 12, centred, 10 dp gaps,
 * wraps on narrow phones. Both words Luckiest 24; Kiki's in brown; an 8 dp ink dot between.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BestCard(best: String, kiki: String, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    val border = BananaTheme.borders.thick
    val shape = rounded(BananaTheme.radii.card)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(sizes.homeBestGap, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(sizes.homeBestGap),
        itemVerticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .background(BananaColors.Cream, shape)
            .border(border, BananaColors.Ink, shape)
            .padding(horizontal = sizes.homeBestPaddingH + border, vertical = sizes.homeBestPaddingV + border),
    ) {
        Text(best, style = BananaTheme.type.homeBest, color = BananaColors.Ink, modifier = Modifier.padding(top = sizes.homeBestOptical))
        Box(Modifier.size(sizes.homeBestDot).background(BananaColors.Ink, CircleShape))
        Text(kiki, style = BananaTheme.type.homeBest, color = BananaColors.KikiBrown, modifier = Modifier.padding(top = sizes.homeBestOptical))
    }
}

/**
 * The Daily chip's badge: pink, radius 8. A streak shows the flame (16) and the count, 700 13;
 * streak 0 shows "New", 700 12 (23c).
 */
@Composable
fun DailyBadge(text: String, withFlame: Boolean, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    val shape = rounded(BananaTheme.radii.dailyBadge)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sizes.dailyBadgeGap),
        modifier = modifier
            .background(BananaColors.PinkAction, shape)
            .then(
                if (withFlame) {
                    Modifier.padding(
                        start = sizes.dailyBadgePaddingStart,
                        end = sizes.dailyBadgePaddingEnd,
                        top = sizes.dailyBadgePaddingV,
                        bottom = sizes.dailyBadgePaddingV,
                    )
                } else {
                    Modifier.padding(horizontal = sizes.dailyBadgeNewPaddingH, vertical = sizes.dailyBadgeNewPaddingV)
                },
            ),
    ) {
        if (withFlame) BananaIcon(R.drawable.ic_streak, tint = BananaColors.Ink, size = sizes.dailyBadgeIcon)
        Text(
            text,
            style = if (withFlame) BananaTheme.type.dailyBadge else BananaTheme.type.dailyBadgeNew,
            color = BananaColors.Ink,
        )
    }
}
