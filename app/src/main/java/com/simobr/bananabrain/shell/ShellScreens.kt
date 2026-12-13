package com.simobr.bananabrain.shell

import androidx.annotation.StringRes
import androidx.navigation.NavController
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.feature.consent.state.AdsExplainerRoute
import com.simobr.bananabrain.feature.daily.state.DailyDoneRoute
import com.simobr.bananabrain.feature.daily.state.DailyIntroRoute
import com.simobr.bananabrain.feature.onboarding.state.OnboardingRoute
import com.simobr.bananabrain.feature.onboarding.state.TutorialNextRoute
import com.simobr.bananabrain.feature.onboarding.state.TutorialTapOneRoute
import com.simobr.bananabrain.feature.play.state.PlayRoute

/**
 * One way into a route: its screen ID and the routes navigated from Home to reach it, so a sheet
 * or dialog opens over the screen it belongs to (10 over Play, 20b over Settings, ...).
 */
data class ScreenEntry(val key: String, val id: String, @StringRes val title: Int, val path: List<Any>)

/** Every route of the shell, in design order. */
object ShellScreens {
    val all: List<ScreenEntry> = listOf(
        ScreenEntry("01", "01", R.string.screen_01, listOf(OnboardingRoute)),
        ScreenEntry("02a", "02a", R.string.screen_02a, listOf(OnboardingRoute, TutorialTapOneRoute())),
        ScreenEntry("02b", "02b", R.string.screen_02b, listOf(OnboardingRoute, TutorialTapOneRoute(), TutorialNextRoute())),
        ScreenEntry("03", "03", R.string.screen_03, listOf(OnboardingRoute, TutorialTapOneRoute(), AdsExplainerRoute)),
        ScreenEntry("05", "05", R.string.screen_05, emptyList()),
        ScreenEntry("06", "06–09", R.string.mode_endless, listOf(PlayRoute(Mode.ENDLESS))),
        ScreenEntry("23g", "23g", R.string.mode_blitz, listOf(PlayRoute(Mode.BLITZ))),
        ScreenEntry("23h", "23h", R.string.mode_reverse, listOf(PlayRoute(Mode.REVERSE))),
        // 14 opens 23b instead on a day already played; the bunch itself (and 15) start from 14's button.
        ScreenEntry("14", "14", R.string.screen_14, listOf(DailyIntroRoute())),
        ScreenEntry("23b", "23b", R.string.screen_23b, listOf(DailyDoneRoute())),
        ScreenEntry("16", "16", R.string.screen_16, listOf(Routes.Records)),
        ScreenEntry("17", "17", R.string.screen_17, listOf(Routes.Closet)),
        ScreenEntry("18", "18", R.string.screen_18, listOf(Routes.PeelsSheet)),
        ScreenEntry("19b", "19a / 19b", R.string.mode_blitz, listOf(Routes.ModeUnlock(Mode.BLITZ))),
        ScreenEntry("19r", "19a / 19b", R.string.mode_reverse, listOf(Routes.ModeUnlock(Mode.REVERSE))),
        ScreenEntry("20a", "20a", R.string.screen_20a, listOf(Routes.Settings)),
        ScreenEntry("20b", "20b", R.string.screen_20b, listOf(Routes.Settings, Routes.ResetConfirm)),
        ScreenEntry("21", "21", R.string.screen_21, listOf(Routes.Settings, Routes.About)),
        ScreenEntry("licences", "21 →", R.string.about_licences, listOf(Routes.Settings, Routes.About, Routes.Licences)),
    )

    fun byKey(key: String): ScreenEntry? = all.firstOrNull { it.key == key }

    /** Opens [entry] on top of Home, one route after another. */
    fun open(nav: NavController, entry: ScreenEntry) {
        nav.goHome()
        entry.path.forEach { nav.navigate(it) }
    }
}
