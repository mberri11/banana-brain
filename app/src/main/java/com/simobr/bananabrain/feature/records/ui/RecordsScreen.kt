package com.simobr.bananabrain.feature.records.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.component.BananaSegmented
import com.simobr.bananabrain.core.designsystem.component.BestCell
import com.simobr.bananabrain.core.designsystem.component.BestPerModeCard
import com.simobr.bananabrain.core.designsystem.component.Histogram
import com.simobr.bananabrain.core.designsystem.component.RecordsCard
import com.simobr.bananabrain.core.designsystem.component.ScreenTopBar
import com.simobr.bananabrain.core.designsystem.component.StatTile
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.stats.RecordsRules
import com.simobr.bananabrain.feature.records.state.RecordsUiState

/** Modes in the order of "Best per mode" and the segmented button. */
private val MODES = listOf(Mode.ENDLESS, Mode.DAILY, Mode.BLITZ, Mode.REVERSE)

/**
 * 16 Records, a tab: "Records"; best per mode; games played, average score, times you beat Kiki,
 * Daily streak; the last 50 scores of the filtered mode; the banner ([banner], above the tabs:
 * null until P12 binds AdMob, and when there is no fill: no empty box); the tabs ([bottomBar]). The cards
 * scroll when they do not fit; the banner and the tabs stay.
 */
@Composable
fun RecordsScreen(
    state: RecordsUiState,
    onFilter: (Mode) -> Unit,
    banner: (@Composable () -> Unit)?,
    bottomBar: @Composable () -> Unit,
) {
    val sizes = BananaTheme.sizes
    Column(
        Modifier
            .fillMaxSize()
            .background(BananaColors.Cream),
    ) {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars.union(WindowInsets(top = BananaTheme.spacing.safeTop))))
        ScreenTopBar(stringResource(R.string.records_title), icon = null, iconDescription = null, onIcon = {})
        Column(
            verticalArrangement = Arrangement.spacedBy(sizes.recordsGap),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = sizes.recordsPaddingH),
        ) {
            BestPerModeCard(stringResource(R.string.records_best_per_mode), MODES.map { bestCell(state, it) })
            Stats(state)
            HistogramCard(state, onFilter)
        }
        if (banner != null) {
            Column(
                Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(start = sizes.recordsPaddingH, end = sizes.recordsPaddingH, top = sizes.recordsGap, bottom = sizes.recordsBannerBottom),
            ) { banner() }
        }
        bottomBar()
    }
}

@Composable
private fun bestCell(state: RecordsUiState, mode: Mode): BestCell {
    val best = state.records.best[mode]
    val value = when {
        best == null -> stringResource(R.string.records_none)
        mode == Mode.DAILY -> stringResource(R.string.records_daily_best, best, state.dailyBoards)
        else -> best.toString()
    }
    return BestCell(value, shortName(mode))
}

@Composable
private fun Stats(state: RecordsUiState) {
    val sizes = BananaTheme.sizes
    val stats = state.stats
    val average = stats.averageScore?.let { stringResource(R.string.records_average_value, it) } ?: stringResource(R.string.records_none)
    Column(verticalArrangement = Arrangement.spacedBy(sizes.recordsStatGap)) {
        StatRow(
            { StatTile(stringResource(R.string.records_games_played), stats.gamesPlayed.toString(), it) },
            { StatTile(stringResource(R.string.records_average), average, it) },
        )
        StatRow(
            { StatTile(stringResource(R.string.records_beat_kiki), stats.timesBeatKiki.toString(), it) },
            {
                StatTile(
                    stringResource(R.string.records_streak),
                    stringResource(R.string.records_streak_value, state.records.streak, state.records.bestStreak),
                    it,
                )
            },
        )
    }
}

/** Two equal tiles, as tall as the taller one (a label that wraps at 320 dp / font 1.3×). */
@Composable
private fun StatRow(start: @Composable (Modifier) -> Unit, end: @Composable (Modifier) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(BananaTheme.sizes.recordsStatGap),
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
    ) {
        start(Modifier.weight(1f).fillMaxHeight())
        end(Modifier.weight(1f).fillMaxHeight())
    }
}

@Composable
private fun HistogramCard(state: RecordsUiState, onFilter: (Mode) -> Unit) {
    val counts = state.stats.histogram
    val labels = counts.indices.map { it.toString() }
    val bars = counts.mapIndexed { i, c -> pluralStringResource(R.plurals.records_cd_bar, c, labels[i], c) }.joinToString()
    RecordsCard {
        Text(
            pluralStringResource(R.plurals.records_last_scores, RecordsRules.HISTOGRAM_LAST, RecordsRules.HISTOGRAM_LAST),
            style = BananaTheme.type.recordsChartTitle,
            color = BananaColors.Ink,
        )
        BananaSegmented(
            options = MODES.map { shortName(it) },
            selectedIndex = MODES.indexOf(state.filter),
            onSelect = { onFilter(MODES[it]) },
            modifier = Modifier.fillMaxWidth(),
        )
        Histogram(
            counts = counts,
            axisLabels = labels,
            pinkFrom = state.pinkFrom,
            kikiBin = state.kikiLine,
            kikiLabel = stringResource(R.string.records_kiki_line, state.kikiLine),
            description = stringResource(R.string.records_cd_histogram, bars),
        )
    }
}

@Composable
private fun shortName(mode: Mode): String = stringResource(
    when (mode) {
        Mode.ENDLESS -> R.string.mode_endless
        Mode.DAILY -> R.string.records_mode_daily
        Mode.BLITZ -> R.string.mode_blitz
        Mode.REVERSE -> R.string.mode_reverse
    },
)
