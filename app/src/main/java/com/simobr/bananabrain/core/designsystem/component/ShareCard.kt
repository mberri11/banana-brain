package com.simobr.bananabrain.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.text.style.TextAlign
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.modifier.rounded
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme

/** Words on the 13a card; numbers and mode come from the run, the rest from strings.xml. */
data class ShareCardText(
    val title: String,
    val you: String,
    val vs: String,
    val kiki: String,
    /** "Endless · 29 Nov 2026" (mode + local date). */
    val meta: String,
    val appName: String,
    val tagline: String,
)

/**
 * 13a share card "I beat Kiki" (9:16, 360 × 640 dp; exported × 3 = 1080 × 1920 px), from
 * design/source BB Screens C: banana yellow, 2 dp ink border, the burst at (−220, −180), title,
 * "10 vs 9", shocked Kiki in the equipped outfit, mode + date, and the app footer.
 * No ads, no QR, no personal data. Drawn as an image only, never shown as a screen.
 */
@Composable
fun ShareCard(text: ShareCardText, outfit: KikiOutfit, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    val type = BananaTheme.type
    val border = BananaTheme.borders.thin
    Box(
        modifier
            .size(sizes.shareCardWidth, sizes.shareCardHeight)
            .background(BananaColors.Banana)
            .clipToBounds()
            .border(border, BananaColors.Ink),
    ) {
        // CSS absolute positions start inside the border.
        Burst(x = sizes.shareBurstX + border, y = sizes.shareBurstY + border, turning = false)
        Column(
            verticalArrangement = Arrangement.spacedBy(sizes.shareCardGap),
            modifier = Modifier
                .fillMaxSize()
                .padding(border)
                .padding(
                    start = sizes.shareCardPaddingH,
                    end = sizes.shareCardPaddingH,
                    top = sizes.shareCardPaddingTop,
                    bottom = sizes.shareCardPaddingBottom,
                ),
        ) {
            Text(
                text.title,
                style = type.shareTitle,
                color = BananaColors.Ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            VsNumbers(
                you = text.you,
                kiki = text.kiki,
                vs = text.vs,
                numberStyle = type.shareNumber,
                vsStyle = type.shareVs,
                gap = sizes.shareNumbersGap,
                vsBottom = sizes.shareVsBottom,
                modifier = Modifier.fillMaxWidth().padding(top = sizes.shareNumbersTop),
            )
            KikiImage(
                KikiPose.Shocked,
                outfit = outfit,
                contentDescription = null,
                modifier = Modifier
                    .padding(top = sizes.shareKikiTop)
                    .size(sizes.shareKikiWidth, sizes.shareKikiHeight)
                    .align(Alignment.CenterHorizontally),
            )
            Text(
                text.meta,
                style = type.shareDate,
                color = BananaColors.Ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.weight(1f))
            ShareFooter(text.appName, text.tagline, BananaColors.Ink)
        }
    }
}

/** The app footer of 13a / 13b: the icon tile (2 dp ink border) and "Banana Brain" over the tagline in [color]. */
@Composable
private fun ShareFooter(appName: String, tagline: String, color: Color) {
    val sizes = BananaTheme.sizes
    val type = BananaTheme.type
    val border = BananaTheme.borders.thin
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sizes.shareFooterGap),
    ) {
        val tile = rounded(BananaTheme.radii.shareIcon)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(sizes.shareIcon)
                .clip(tile)
                .border(border, BananaColors.Ink, tile),
        ) {
            BananaArt(
                R.drawable.art_icon_full,
                Modifier.offset(border, border).requiredSize(sizes.shareIconArt),
            )
        }
        Column {
            Text(
                appName,
                style = type.shareAppName,
                color = color,
                modifier = Modifier.padding(top = sizes.shareAppNameTop),
            )
            Text(tagline, style = type.shareTagline, color = color)
        }
    }
}

/** Words on the 13b card; numbers come from the saved bunch, the rest from strings.xml. */
data class DailyShareCardText(
    val title: String,
    /** "Sunday 29 Nov 2026" (the bunch's local date). */
    val date: String,
    /** "4/5". */
    val score: String,
    /** "38.4 s". */
    val time: String,
    /** "12-day streak", or null when there is no streak to show. */
    val streak: String?,
    val appName: String,
    val tagline: String,
)

/** One board mark on 13b: cleared = peeled banana with N, missed = splat, not played = hidden. */
data class ShareBoardMark(val n: Int, val state: TileState)

/**
 * 13b share card "Daily Bunch" (9:16, 360 × 640 dp; exported × 3 = 1080 × 1920 px), from
 * design/source BB Screens C: jungle, 2 dp ink border, title, date, the five board marks with
 * their N, "4/5" (outlined, banana) + "38.4 s", the streak pill, Kiki clapping in the equipped
 * outfit, the app footer. No ads, no QR, no personal data. Drawn as an image only.
 */
@Composable
fun DailyShareCard(text: DailyShareCardText, boards: List<ShareBoardMark>, outfit: KikiOutfit, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    val type = BananaTheme.type
    val border = BananaTheme.borders.thin
    Box(
        modifier
            .size(sizes.shareCardWidth, sizes.shareCardHeight)
            .background(BananaColors.Jungle)
            .clipToBounds()
            .border(border, BananaColors.Ink),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(sizes.shareDailyGap),
            modifier = Modifier
                .fillMaxSize()
                .padding(border)
                .padding(
                    start = sizes.shareCardPaddingH,
                    end = sizes.shareCardPaddingH,
                    top = sizes.shareCardPaddingTop,
                    bottom = sizes.shareCardPaddingBottom,
                ),
        ) {
            Text(text.title, style = type.shareDailyTitle, color = BananaColors.Cream, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Text(text.date, style = type.shareDailyDate, color = BananaColors.Cream, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Row(
                horizontalArrangement = Arrangement.spacedBy(sizes.shareDailyBoardsGap, Alignment.CenterHorizontally),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = sizes.shareDailyBoardsTop),
            ) {
                boards.forEach { mark ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(sizes.shareDailyBoardLabelGap),
                    ) {
                        BananaTile(mark.n, mark.state)
                        Text(mark.n.toString(), style = type.shareDailyBoardLabel, color = BananaColors.Cream)
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(sizes.shareDailyScoreGap, Alignment.CenterHorizontally),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = sizes.shareDailyScoreTop),
            ) {
                OutlinedDisplayText(
                    text.score,
                    style = type.shareDailyScore,
                    color = BananaColors.Banana,
                    outline = BananaTheme.textOutlines.bigNumber,
                    modifier = Modifier.alignByBaseline(),
                )
                Text(text.time, style = type.shareDailyTime, color = BananaColors.Cream, modifier = Modifier.alignByBaseline())
            }
            text.streak?.let { streak ->
                val pill = rounded(BananaTheme.radii.sharePill)
                val pillBorder = BananaTheme.borders.thick
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(sizes.shareStreakGap),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .background(BananaColors.PinkAction, pill)
                        .border(pillBorder, BananaColors.Ink, pill)
                        .padding(horizontal = sizes.shareStreakPaddingH + pillBorder, vertical = sizes.shareStreakPaddingV + pillBorder),
                ) {
                    BananaIcon(R.drawable.ic_streak, tint = BananaColors.Ink, size = sizes.shareStreakIcon)
                    Text(streak, style = type.shareDailyStreak, color = BananaColors.Ink)
                }
            }
            KikiImage(
                KikiPose.Clapping,
                outfit = outfit,
                contentDescription = null,
                modifier = Modifier
                    .size(sizes.shareDailyKikiWidth, sizes.shareDailyKikiHeight)
                    .align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.weight(1f))
            ShareFooter(text.appName, text.tagline, BananaColors.Cream)
        }
    }
}
