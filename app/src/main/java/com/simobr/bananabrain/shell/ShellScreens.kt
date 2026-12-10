package com.simobr.bananabrain.shell

import androidx.annotation.StringRes
import androidx.navigation.NavController
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.domain.model.Mode

/**
 * One way into a route: its screen ID and the routes navigated from Home to reach it, so a sheet
 * or dialog opens over the screen it belongs to (10 over Play, 20b over Settings, ...).
 */
data class ScreenEntry(val key: String, val id: String, @StringRes val title: Int, val path: List<Any>)

/** Every route of the shell, in design order. */
object ShellScreens {
    val all: List<ScreenEntry> = listOf(
        ScreenEntry("01", "01", R.string.screen_01, listOf(Routes.Onboarding)),
        ScreenEntry("02a", "02a", R.string.screen_02a, listOf(Routes.Onboarding, Routes.TutorialTap1)),
        ScreenEntry("02b", "02b", R.string.screen_02b, listOf(Routes.Onboarding, Routes.TutorialTap1, Routes.TutorialNext)),
        ScreenEntry("03", "03", R.string.screen_03, listOf(Routes.Onboarding, Routes.TutorialTap1, Routes.AdsExplainer)),
        ScreenEntry("05", "05", R.string.screen_05, emptyList()),
        ScreenEntry("06", "06–09", R.string.mode_endless, listOf(Routes.Play(Mode.ENDLESS))),
        ScreenEntry("23g", "23g", R.string.mode_blitz, listOf(Routes.Play(Mode.BLITZ))),
        ScreenEntry("23h", "23h", R.string.mode_reverse, listOf(Routes.Play(Mode.REVERSE))),
        ScreenEntry("10", "10", R.string.screen_10, listOf(Routes.Play(Mode.ENDLESS), Routes.StealSheet)),
        ScreenEntry("23d", "23d", R.string.screen_23d, listOf(Routes.Play(Mode.ENDLESS), Routes.LeaveRun)),
        ScreenEntry("11", "11a / 11b", R.string.mode_endless, listOf(Routes.GameOver(Mode.ENDLESS))),
        ScreenEntry("12", "12", R.string.mode_endless, listOf(Routes.Play(Mode.ENDLESS), Routes.KikiDrops(Mode.ENDLESS))),
        ScreenEntry("14", "14", R.string.screen_14, listOf(Routes.DailyIntro)),
        ScreenEntry("14p", "14 · play", R.string.screen_14_play, listOf(Routes.DailyPlay)),
        ScreenEntry("14l", "14 · leave", R.string.screen_14_leave, listOf(Routes.DailyPlay, Routes.LeaveDaily)),
        ScreenEntry("12d", "12", R.string.mode_daily, listOf(Routes.DailyPlay, Routes.KikiDrops(Mode.DAILY))),
        ScreenEntry("15", "15", R.string.screen_15, listOf(Routes.DailyResult)),
        ScreenEntry("23b", "23b", R.string.screen_23b, listOf(Routes.DailyDone)),
        ScreenEntry("16", "16", R.string.screen_16, listOf(Routes.Records)),
        ScreenEntry("17", "17", R.string.screen_17, listOf(Routes.Closet)),
        ScreenEntry("18", "18", R.string.screen_18, listOf(Routes.PeelsSheet)),
        ScreenEntry("19b", "19a / 19b", R.string.mode_blitz, listOf(Routes.ModeUnlock(Mode.BLITZ))),
        ScreenEntry("19r", "19a / 19b", R.string.mode_reverse, listOf(Routes.ModeUnlock(Mode.REVERSE))),
        ScreenEntry("20a", "20a", R.string.screen_20a, listOf(Routes.Settings)),
        ScreenEntry("20b", "20b", R.string.screen_20b, listOf(Routes.Settings, Routes.ResetConfirm)),
        ScreenEntry("21", "21", R.string.screen_21, listOf(Routes.Settings, Routes.About)),
    )

    fun byKey(key: String): ScreenEntry? = all.firstOrNull { it.key == key }

    /** Opens [entry] on top of Home, one route after another. */
    fun open(nav: NavController, entry: ScreenEntry) {
        nav.goHome()
        entry.path.forEach { nav.navigate(it) }
    }
}
