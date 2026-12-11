package com.simobr.bananabrain.feature.daily.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.component.DailyShareCard
import com.simobr.bananabrain.core.designsystem.component.DailyShareCardText
import com.simobr.bananabrain.core.designsystem.component.ShareBoardMark
import com.simobr.bananabrain.core.designsystem.component.TileState
import com.simobr.bananabrain.core.share.ShareCardExport
import com.simobr.bananabrain.core.share.rememberShareImage
import com.simobr.bananabrain.feature.daily.state.DailyShareUi
import java.text.NumberFormat
import java.time.Duration
import java.time.format.DateTimeFormatter
import kotlin.math.roundToLong

/** Milliseconds → seconds with one decimal in the phone's locale ("38.4"), rounded to the nearest tenth. */
@Composable
fun rememberSeconds(): (Long) -> String {
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) {
        NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = 1
            maximumFractionDigits = 1
        }
    }
    return remember(format) { { ms -> format.format((ms / MS_PER_TENTH).roundToLong() / TENTHS) } }
}

/** "9 h 12 m": hours and minutes left, minutes rounded up (0 h 0 m only when it is open). */
@Composable
fun countdownText(left: Duration): String {
    val minutes = (left.toMillis() + MS_PER_MIN - 1) / MS_PER_MIN
    return stringResource(R.string.daily_countdown, (minutes / MIN_PER_H).toInt(), (minutes % MIN_PER_H).toInt())
}

/** "4/5 · 38.4 s". */
@Composable
fun resultText(cleared: Int, boardCount: Int, totalMs: Long): String =
    stringResource(R.string.daily_result_value, cleared, boardCount, rememberSeconds()(totalMs))

/** The 13b words for [share]: "Daily Bunch", "Sunday 29 Nov 2026", "4/5", "38.4 s", "12-day streak". */
@Composable
fun dailyShareCardText(share: DailyShareUi): DailyShareCardText {
    val locale = LocalConfiguration.current.locales[0]
    val pattern = stringResource(R.string.share_daily_date_pattern)
    val date = remember(pattern, locale, share.date) { DateTimeFormatter.ofPattern(pattern, locale).format(share.date) }
    return DailyShareCardText(
        title = stringResource(R.string.daily_title),
        date = date,
        score = stringResource(R.string.share_daily_score, share.cleared, share.boardCount),
        time = stringResource(R.string.daily_seconds, rememberSeconds()(share.totalMs)),
        streak = if (share.streak > 0) pluralStringResource(R.plurals.share_daily_streak, share.streak, share.streak) else null,
        appName = stringResource(R.string.app_name),
        tagline = stringResource(R.string.share_card_tagline),
    )
}

/** 13b board marks: cleared = peeled banana with N, missed = splat, not reached = hidden. */
fun shareMarks(share: DailyShareUi): List<ShareBoardMark> = share.boards.map { b ->
    ShareBoardMark(
        n = b.n,
        state = when {
            !b.played -> TileState.Hidden
            b.cleared -> TileState.Peeled
            else -> TileState.Wrong
        },
    )
}

/**
 * The 13b card of [share], through the 13a pipeline (off-screen → PNG in cacheDir/share/ →
 * FileProvider → Sharesheet) with "Daily Bunch 29 Nov: 4/5 in 38.4 s. Same boards for everyone today."
 */
@Composable
fun rememberDailyShare(share: DailyShareUi): () -> Unit {
    val locale = LocalConfiguration.current.locales[0]
    val pattern = stringResource(R.string.share_daily_text_date_pattern)
    val day = remember(pattern, locale, share.date) { DateTimeFormatter.ofPattern(pattern, locale).format(share.date) }
    val text = dailyShareCardText(share)
    val message = stringResource(R.string.share_daily_text, day, share.cleared, share.boardCount, rememberSeconds()(share.totalMs))
    return rememberShareImage(ShareCardExport.dailyFileName(share.date.toString()), message) {
        DailyShareCard(text, shareMarks(share), share.outfit)
    }
}

private const val MS_PER_TENTH = 100.0
private const val TENTHS = 10.0
private const val MS_PER_MIN = 60_000L
private const val MIN_PER_H = 60L
