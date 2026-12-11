package com.simobr.bananabrain.feature.daily.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.component.BoardResultsCard
import com.simobr.bananabrain.core.designsystem.component.BoardRowUi
import com.simobr.bananabrain.core.designsystem.component.ButtonSize
import com.simobr.bananabrain.core.designsystem.component.ButtonTone
import com.simobr.bananabrain.core.designsystem.component.DailyBananaRow
import com.simobr.bananabrain.core.designsystem.component.FinishReward
import com.simobr.bananabrain.core.designsystem.component.KikiImage
import com.simobr.bananabrain.core.designsystem.component.KikiPose
import com.simobr.bananabrain.core.designsystem.component.NextBunchCard
import com.simobr.bananabrain.core.designsystem.component.PrimaryButton
import com.simobr.bananabrain.core.designsystem.component.ResultAndStreak
import com.simobr.bananabrain.core.designsystem.component.RuleRow
import com.simobr.bananabrain.core.designsystem.component.ScreenTopBar
import com.simobr.bananabrain.core.designsystem.component.StreakWeekCard
import com.simobr.bananabrain.core.designsystem.component.TodayCard
import com.simobr.bananabrain.core.designsystem.component.WeekDotLook
import com.simobr.bananabrain.core.designsystem.component.WeekDotUi
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.core.domain.daily.WeekDot
import com.simobr.bananabrain.feature.daily.state.DailyDoneUiState
import com.simobr.bananabrain.feature.daily.state.DailyIntroUiState
import com.simobr.bananabrain.feature.daily.state.DailyResultUiState
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as DateTextStyle

/**
 * The frame of 14 / 15 / 23b: edge-to-edge [background], the status-bar zone (or 32 dp), the top
 * bar, a scrolling [content] column and the [bottom] buttons above the 24 dp zone / nav bar.
 */
@Composable
private fun DailyFrame(
    background: Color,
    icon: Int,
    iconDescription: String,
    onIcon: () -> Unit,
    contentTop: Dp,
    gap: Dp,
    bottomGap: Dp,
    bottom: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sizes = BananaTheme.sizes
    val spacing = BananaTheme.spacing
    Column(
        Modifier
            .fillMaxSize()
            .background(background)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
    ) {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars.union(WindowInsets(top = spacing.safeTop))))
        ScreenTopBar(stringResource(R.string.daily_title), icon, iconDescription, onIcon)
        Column(
            verticalArrangement = Arrangement.spacedBy(gap),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = sizes.dailyPaddingH, end = sizes.dailyPaddingH, top = contentTop, bottom = gap),
            content = content,
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(bottomGap),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = sizes.dailyPaddingH),
            content = bottom,
        )
        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars.union(WindowInsets(bottom = sizes.dailyPaddingBottom))))
    }
}

/**
 * 14 Daily Bunch intro: back · "Daily Bunch"; the date; streak + week; the five hidden bananas
 * with their N; the four rules; "Start bunch". Stateless.
 */
@Composable
fun DailyIntroScreen(state: DailyIntroUiState, onBack: () -> Unit, onStart: () -> Unit) {
    val sizes = BananaTheme.sizes
    val locale = LocalConfiguration.current.locales[0]
    val weekdayPattern = stringResource(R.string.daily_intro_weekday_pattern)
    val datePattern = stringResource(R.string.daily_intro_date_pattern)
    val weekday = remember(weekdayPattern, locale, state.date) { DateTimeFormatter.ofPattern(weekdayPattern, locale).format(state.date) }
    val day = remember(datePattern, locale, state.date) { DateTimeFormatter.ofPattern(datePattern, locale).format(state.date) }
    val initials = stringArrayResource(R.array.daily_week_initials)
    val dots = state.week.mapIndexed { i, dot ->
        val dayName = DayOfWeek.MONDAY.plus(i.toLong()).getDisplayName(DateTextStyle.FULL, locale)
        when (dot) {
            WeekDot.Done -> WeekDotUi(initials[i], WeekDotLook.Done, stringResource(R.string.daily_cd_day_done, dayName))
            WeekDot.Today -> WeekDotUi(initials[i], WeekDotLook.Today, stringResource(R.string.daily_cd_day_today, dayName))
            WeekDot.Empty -> WeekDotUi(initials[i], WeekDotLook.Empty, stringResource(R.string.daily_cd_day_empty, dayName))
        }
    }
    val separator = stringResource(R.string.daily_list_separator)
    DailyFrame(
        background = BananaColors.Banana,
        icon = R.drawable.ic_back,
        iconDescription = stringResource(R.string.cd_back),
        onIcon = onBack,
        contentTop = sizes.dailyPaddingTop,
        gap = sizes.dailyGap,
        bottomGap = sizes.dailyGap,
        bottom = {
            PrimaryButton(
                text = stringResource(R.string.daily_start),
                onClick = onStart,
                size = ButtonSize.Share,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        Text(stringResource(R.string.daily_intro_date, weekday, day), style = BananaTheme.type.dailyDate, color = BananaColors.Ink)
        StreakWeekCard(pluralStringResource(R.plurals.daily_streak_days, state.streak, state.streak), dots)
        DailyBananaRow(state.boards)
        Column(verticalArrangement = Arrangement.spacedBy(sizes.ruleGap)) {
            RuleRow(
                R.drawable.ic_daily,
                stringResource(
                    R.string.daily_rule_boards,
                    state.boards.size,
                    state.boards.dropLast(1).joinToString(separator),
                    state.boards.last(),
                ),
            )
            RuleRow(R.drawable.ic_second, pluralStringResource(R.plurals.daily_rule_lives, state.livesPerBoard, state.livesPerBoard))
            RuleRow(R.drawable.ic_endless, stringResource(R.string.daily_rule_same))
            RuleRow(R.drawable.ic_peel, stringResource(R.string.daily_rule_reward, state.reward, state.boards.size))
        }
    }
}

/**
 * 15 Daily Bunch result + streak: close · "Daily Bunch"; Kiki clapping; "Bunch done!"; the board
 * rows; Result + Streak; "+3 for finishing"; Share; "Next bunch in 9 h 12 m". Stateless.
 */
@Composable
fun DailyResultScreen(state: DailyResultUiState, onClose: () -> Unit, onShare: () -> Unit) {
    val sizes = BananaTheme.sizes
    val seconds = rememberSeconds()
    val cleared = stringResource(R.string.daily_board_cleared)
    val missed = stringResource(R.string.daily_board_missed)
    val rows = state.rows.map { b ->
        BoardRowUi(b.n, if (b.cleared) cleared else missed, stringResource(R.string.daily_seconds, seconds(b.ms)), b.cleared)
    }
    DailyFrame(
        background = BananaColors.Cream,
        icon = R.drawable.ic_close,
        iconDescription = stringResource(R.string.daily_cd_close),
        onIcon = onClose,
        contentTop = sizes.resultPaddingTop,
        gap = sizes.resultGap,
        bottomGap = sizes.resultButtonsGap,
        bottom = {
            PrimaryButton(
                text = stringResource(R.string.daily_share),
                onClick = onShare,
                size = ButtonSize.Result,
                icon = R.drawable.ic_share,
                modifier = Modifier.fillMaxWidth(),
            )
            state.nextBunch?.let { left ->
                Text(
                    stringResource(R.string.daily_next_in, countdownText(left)),
                    style = BananaTheme.type.nextIn,
                    color = BananaColors.KikiBrown,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    ) {
        // Spec [20,96 140x161]: at the start edge, not centred.
        KikiImage(
            KikiPose.Clapping,
            outfit = state.outfit,
            contentDescription = stringResource(R.string.daily_cd_kiki),
            modifier = Modifier.size(sizes.resultKikiWidth, sizes.resultKikiHeight),
        )
        Text(
            stringResource(R.string.daily_result_title),
            style = BananaTheme.type.resultTitle,
            color = BananaColors.Ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        BoardResultsCard(rows)
        ResultAndStreak(
            resultLabel = stringResource(R.string.daily_result_label),
            result = resultText(state.cleared, state.boardCount, state.totalMs),
            streakLabel = stringResource(R.string.daily_streak_label),
            streak = state.streak,
            streakBefore = state.streakBefore,
            streakDescription = pluralStringResource(R.plurals.daily_streak_days, state.streak, state.streak),
        )
        state.reward?.let { reward ->
            FinishReward(
                amount = stringResource(R.string.daily_finish_amount, reward),
                text = stringResource(R.string.daily_finish_text),
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

/**
 * 23b Today's bunch is done: back · "Daily Bunch"; Kiki clapping (equipped outfit); the title;
 * Today + streak chip; Next bunch in; Share result; Play Endless. Stateless.
 */
@Composable
fun DailyDoneScreen(state: DailyDoneUiState, onBack: () -> Unit, onShare: () -> Unit, onPlayEndless: () -> Unit) {
    val sizes = BananaTheme.sizes
    DailyFrame(
        background = BananaColors.Banana,
        icon = R.drawable.ic_back,
        iconDescription = stringResource(R.string.cd_back),
        onIcon = onBack,
        contentTop = sizes.dailyPaddingTop,
        gap = sizes.dailyGap,
        bottomGap = sizes.doneButtonsGap,
        bottom = {
            PrimaryButton(
                text = stringResource(R.string.daily_share_result),
                onClick = onShare,
                size = ButtonSize.Medium,
                icon = R.drawable.ic_share,
                modifier = Modifier.fillMaxWidth(),
            )
            PrimaryButton(
                text = stringResource(R.string.daily_play_endless),
                onClick = onPlayEndless,
                size = ButtonSize.CompactS,
                tone = ButtonTone.Cream,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        // Spec [20,104 150x173]: at the start edge, not centred.
        KikiImage(
            KikiPose.Clapping,
            outfit = state.outfit,
            contentDescription = stringResource(R.string.daily_cd_kiki),
            modifier = Modifier.size(sizes.doneKikiWidth, sizes.doneKikiHeight),
        )
        Text(
            stringResource(R.string.daily_done_title),
            style = BananaTheme.type.doneTitle,
            color = BananaColors.Ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        TodayCard(
            label = stringResource(R.string.daily_done_today),
            value = resultText(state.cleared, state.boardCount, state.totalMs),
            streak = if (state.streak > 0) pluralStringResource(R.plurals.daily_streak_chip, state.streak, state.streak) else null,
        )
        NextBunchCard(
            label = stringResource(R.string.daily_next_label),
            countdown = countdownText(state.nextBunch),
            note = stringResource(R.string.daily_next_note),
        )
    }
}
