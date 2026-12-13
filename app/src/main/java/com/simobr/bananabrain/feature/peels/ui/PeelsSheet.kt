package com.simobr.bananabrain.feature.peels.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import com.simobr.bananabrain.core.designsystem.component.TimedSnackbar
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.ads.ui.rewardedUnavailableCaption
import com.simobr.bananabrain.core.designsystem.component.ButtonSize
import com.simobr.bananabrain.core.designsystem.component.EarnRow
import com.simobr.bananabrain.core.designsystem.component.HistoryCard
import com.simobr.bananabrain.core.designsystem.component.HistoryRowUi
import com.simobr.bananabrain.core.designsystem.component.OverlaySheet
import com.simobr.bananabrain.core.designsystem.component.PeelsBalance
import com.simobr.bananabrain.core.designsystem.component.PrimaryButton
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.feature.peels.state.HistoryEntryUi
import com.simobr.bananabrain.feature.peels.state.PeelsUiState
import com.simobr.bananabrain.feature.peels.state.ReasonUi
import java.time.format.DateTimeFormatter
import kotlin.math.abs

/**
 * 18 Peels sheet over the screen below: "Your peels" + balance; "+3 Watch ad" (disabled with its
 * 23a / 23e caption when no ad may show); how to earn; what peels buy; the latest ledger rows;
 * 23a's snackbar when the tapped ad failed. Stateless.
 */
@Composable
fun PeelsSheet(state: PeelsUiState, onDismiss: () -> Unit, onWatchAd: () -> Unit, onSnackbarDismiss: () -> Unit = {}) {
    val sizes = BananaTheme.sizes
    val type = BananaTheme.type
    Box(Modifier.fillMaxSize()) {
        OverlaySheet(onDismiss) {
            Column(
                verticalArrangement = Arrangement.spacedBy(sizes.sheetGap),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = sizes.sheetPaddingH + BananaTheme.borders.thick,
                        end = sizes.sheetPaddingH + BananaTheme.borders.thick,
                        top = sizes.sheetPaddingTop,
                    ),
            ) {
                PeelsBalance(stringResource(R.string.peels_your_peels), state.balance)
                PrimaryButton(
                    text = stringResource(R.string.peels_watch_ad, state.adAmount),
                    onClick = onWatchAd,
                    enabled = state.adReady,
                    size = ButtonSize.Result,
                    subLabel = rewardedUnavailableCaption(state.ad),
                    icon = R.drawable.ic_ad,
                    modifier = Modifier.fillMaxWidth(),
                )
                Column(verticalArrangement = Arrangement.spacedBy(sizes.earnRowGap)) {
                    EarnRow(stringResource(R.string.peels_amount, state.earnDailyOpen), stringResource(R.string.peels_earn_daily_open))
                    EarnRow(stringResource(R.string.peels_amount, state.earnNewBest), stringResource(R.string.peels_earn_new_best))
                    EarnRow(stringResource(R.string.peels_amount, state.earnBeatKiki), stringResource(R.string.peels_earn_beat_kiki))
                    EarnRow(stringResource(R.string.peels_amount, state.earnDaily), stringResource(R.string.peels_earn_daily))
                    EarnRow(
                        stringResource(R.string.peels_amount_ad, state.earnAdFirst, state.earnAdAfter),
                        stringResource(R.string.peels_earn_ad),
                    )
                }
                Text(
                    stringResource(
                        R.string.peels_spend,
                        state.spendSteal,
                        state.spendSecondChance,
                        state.spendBlitz,
                        state.spendReverse,
                        state.spendOutfit,
                    ),
                    style = type.spendLine,
                    color = BananaColors.KikiBrown,
                )
                if (state.history.isNotEmpty()) HistoryCard(state.history.map { historyRow(it) })
                Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
        if (state.adSnackbar) {
            TimedSnackbar(stringResource(R.string.ad_snackbar_no_ad), stringResource(R.string.ad_snackbar_ok), onSnackbarDismiss)
        }
    }
}

@Composable
private fun historyRow(e: HistoryEntryUi): HistoryRowUi {
    val locale = LocalConfiguration.current.locales[0]
    val pattern = stringResource(if (e.today) R.string.peels_history_time_today else R.string.peels_history_time_older)
    val time = remember(pattern, locale, e.at) { DateTimeFormatter.ofPattern(pattern, locale).format(e.at) }
    return HistoryRowUi(
        amount = stringResource(if (e.amount < 0) R.string.peels_history_minus else R.string.peels_history_plus, abs(e.amount)),
        label = reasonText(e.reason),
        time = time,
    )
}

@Composable
private fun reasonText(reason: ReasonUi): String = when (reason) {
    ReasonUi.DailyOpen -> stringResource(R.string.peels_reason_daily_open)
    ReasonUi.NewBest -> stringResource(R.string.peels_reason_new_best)
    is ReasonUi.BeatKiki -> stringResource(R.string.peels_reason_beat_kiki, modeName(reason.mode))
    ReasonUi.DailyComplete -> stringResource(R.string.peels_reason_daily_complete)
    ReasonUi.AdReward -> stringResource(R.string.peels_reason_ad)
    ReasonUi.Steal -> stringResource(R.string.peels_reason_steal)
    ReasonUi.SecondChance -> stringResource(R.string.peels_reason_second_chance)
    is ReasonUi.Unlock -> stringResource(R.string.peels_reason_unlock, modeName(reason.mode))
    is ReasonUi.Outfit -> reason.name
    is ReasonUi.Other -> reason.reason
}

@Composable
private fun modeName(mode: Mode): String = stringResource(
    when (mode) {
        Mode.ENDLESS -> R.string.mode_endless
        Mode.DAILY -> R.string.mode_daily
        Mode.BLITZ -> R.string.mode_blitz
        Mode.REVERSE -> R.string.mode_reverse
    },
)
