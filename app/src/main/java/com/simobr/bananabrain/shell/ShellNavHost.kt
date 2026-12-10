package com.simobr.bananabrain.shell

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.toRoute
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.audio.MusicScene
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.feature.play.state.PlayExit
import com.simobr.bananabrain.feature.play.state.PlayRoute
import com.simobr.bananabrain.feature.play.ui.PlayDestination

/** Peels shown on placeholder chips until the real screens read the ledger. */
private const val PLACEHOLDER_PEELS = 0

private val dialogProps = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)

/**
 * Every route of the design with its LOGIC Back behaviour. [leaveApp] finishes the activity
 * (01 and Home when something is under them; at the root, Home lets the system go home so the
 * predictive back-to-home animation plays).
 */
@Composable
fun ShellNavHost(
    navController: NavHostController,
    leaveApp: () -> Unit,
    modifier: Modifier = Modifier,
    playContent: @Composable (route: PlayRoute, onExit: (PlayExit) -> Unit, onShown: () -> Unit) -> Unit =
        { route, onExit, onShown -> PlayDestination(route, onExit, onShown) },
) {
    val nav = navController
    NavHost(nav, startDestination = Routes.Home, modifier = modifier) {
        // ---- 01–03 first run -------------------------------------------------------------------
        composable<Routes.Onboarding> {
            BackHandler { leaveApp() }
            Placeholder("01", stringResource(R.string.screen_01), stringResource(R.string.back_leave_app), MusicScene.MENU) {
                GoButton("02a", stringResource(R.string.btn_show_me)) { nav.navigate(Routes.TutorialTap1) }
                GoButton("03", stringResource(R.string.btn_skip)) { nav.navigate(Routes.AdsExplainer) }
            }
        }
        composable<Routes.TutorialTap1> {
            BackTo(nav, Routes.Onboarding)
            Placeholder("02a", stringResource(R.string.screen_02a), stringResource(R.string.back_to_01), MusicScene.MENU) {
                GoButton("02b", stringResource(R.string.btn_tap_1)) { nav.navigate(Routes.TutorialNext) }
                GoButton("03", stringResource(R.string.btn_skip)) { nav.navigate(Routes.AdsExplainer) }
            }
        }
        composable<Routes.TutorialNext> {
            BackTo(nav, Routes.TutorialTap1)
            Placeholder("02b", stringResource(R.string.screen_02b), stringResource(R.string.back_to_02a), MusicScene.MENU) {
                GoButton("03", stringResource(R.string.btn_tap_3)) { nav.navigate(Routes.AdsExplainer) }
                GoButton("03", stringResource(R.string.btn_skip)) { nav.navigate(Routes.AdsExplainer) }
            }
        }
        composable<Routes.AdsExplainer> {
            BackTo(nav, Routes.TutorialTap1)
            Placeholder("03", stringResource(R.string.screen_03), stringResource(R.string.back_to_02a), MusicScene.MENU) {
                // 04 is Google's UMP form drawn over this screen (P12); either way → 05 Home.
                GoButton("04 → 05", stringResource(R.string.btn_continue)) { nav.goHome() }
            }
        }

        // ---- 05 Home + tabs ----------------------------------------------------------------------
        composable<Routes.Home> {
            // At the root the system handles Back (leave the app, predictive back-to-home).
            val hasBelow = remember { nav.previousBackStackEntry != null }
            BackHandler(enabled = hasBelow) { leaveApp() }
            Placeholder(
                "05",
                stringResource(R.string.screen_05),
                stringResource(R.string.back_leave_app),
                MusicScene.MENU,
                topBar = { PeelsTopBar(PLACEHOLDER_PEELS, { nav.navigate(Routes.PeelsSheet) }, { nav.navigate(Routes.Settings) }) },
                bottomBar = { TabsBar(Tab.PLAY) { nav.goTab(it) } },
            ) {
                GoButton("06", stringResource(R.string.btn_peel)) { nav.navigate(PlayRoute(Mode.ENDLESS)) }
                GoButton("14", stringResource(R.string.mode_daily)) { nav.navigate(Routes.DailyIntro) }
                GoButton("23b", stringResource(R.string.screen_23b)) { nav.navigate(Routes.DailyDone) }
                GoButton("19a", stringResource(R.string.screen_19, stringResource(R.string.mode_blitz))) {
                    nav.navigate(Routes.ModeUnlock(Mode.BLITZ))
                }
                GoButton("19a", stringResource(R.string.screen_19, stringResource(R.string.mode_reverse))) {
                    nav.navigate(Routes.ModeUnlock(Mode.REVERSE))
                }
                GoButton("23g", stringResource(R.string.mode_blitz)) { nav.navigate(PlayRoute(Mode.BLITZ)) }
                GoButton("23h", stringResource(R.string.mode_reverse)) { nav.navigate(PlayRoute(Mode.REVERSE)) }
            }
        }
        composable<Routes.Records> {
            BackTo(nav, Routes.Home)
            Placeholder(
                "16",
                stringResource(R.string.screen_16),
                stringResource(R.string.back_to_home),
                MusicScene.MENU,
                topBar = { BackTopBar(stringResource(R.string.screen_16)) { nav.backTo(Routes.Home) } },
                bottomBar = { TabsBar(Tab.RECORDS) { nav.goTab(it) } },
            ) {}
        }
        composable<Routes.Closet> {
            BackTo(nav, Routes.Home)
            Placeholder(
                "17",
                stringResource(R.string.screen_17),
                stringResource(R.string.back_to_home),
                MusicScene.MENU,
                topBar = { PeelsTopBar(PLACEHOLDER_PEELS, { nav.navigate(Routes.PeelsSheet) }, onSettings = null) },
                bottomBar = { TabsBar(Tab.CLOSET) { nav.goTab(it) } },
            ) {}
        }
        dialog<Routes.PeelsSheet>(dialogProperties = dialogProps) {
            DialogPlaceholder("18", stringResource(R.string.screen_18), stringResource(R.string.back_close)) {
                GoButton("18", stringResource(R.string.btn_watch_ad)) { nav.popBackStack() }
            }
        }
        dialog<Routes.ModeUnlock>(dialogProperties = dialogProps) { entry ->
            val mode = entry.toRoute<Routes.ModeUnlock>().mode
            DialogPlaceholder("19a / 19b", stringResource(R.string.screen_19, modeName(mode)), stringResource(R.string.back_close)) {
                GoButton("05", stringResource(R.string.btn_unlock)) { nav.popBackStack() }
                GoButton("18", stringResource(R.string.btn_get_peels)) {
                    nav.navigate(Routes.PeelsSheet) { popUpTo<Routes.ModeUnlock> { inclusive = true } }
                }
                GoButton("05", stringResource(R.string.btn_not_now)) { nav.popBackStack() }
            }
        }

        // ---- 06–12 a run ---------------------------------------------------------------------
        composable<PlayRoute> { entry ->
            val feedback = LocalFeedback.current
            playContent(
                entry.toRoute<PlayRoute>(),
                { exit ->
                    when (exit) {
                        PlayExit.Home -> nav.goHome()
                        is PlayExit.GameOver ->
                            nav.navigate(Routes.GameOver(exit.mode)) { popUpTo<PlayRoute> { inclusive = true } }
                        is PlayExit.KikiDrops -> nav.navigate(Routes.KikiDrops(exit.mode))
                    }
                },
                { feedback.setMusicScene(MusicScene.BOARD) },
            )
        }
        composable<Routes.GameOver> { entry ->
            val mode = entry.toRoute<Routes.GameOver>().mode
            BackHandler { nav.goHome() } // save the run (P07), then Home; interstitial check (P12)
            Placeholder("11a / 11b", stringResource(R.string.screen_11, modeName(mode)), stringResource(R.string.back_save_home), MusicScene.MENU) {
                if (mode != Mode.DAILY) {
                    GoButton("06", stringResource(R.string.btn_second_chance)) {
                        nav.navigate(PlayRoute(mode)) { popUpTo<Routes.GameOver> { inclusive = true } }
                    }
                }
                GoButton("06", stringResource(R.string.btn_play_again)) {
                    nav.navigate(PlayRoute(mode)) { popUpTo<Routes.GameOver> { inclusive = true } }
                }
                GoButton("05", stringResource(R.string.btn_home)) { nav.goHome() }
            }
        }
        composable<Routes.KikiDrops> { entry ->
            val mode = entry.toRoute<Routes.KikiDrops>().mode
            val keepGoing = { nav.keepGoing(mode) }
            BackHandler { keepGoing() }
            Placeholder("12", stringResource(R.string.screen_12, modeName(mode)), stringResource(R.string.back_keep_going), MusicScene.MENU) {
                GoButton("13", stringResource(R.string.btn_share)) {}
                GoButton(if (mode == Mode.DAILY) "15" else "06", stringResource(R.string.btn_keep_going), keepGoing)
            }
        }

        // ---- 14 / 15 / 23b Daily Bunch ----------------------------------------------------------
        composable<Routes.DailyIntro> {
            BackTo(nav, Routes.Home)
            Placeholder(
                "14",
                stringResource(R.string.screen_14),
                stringResource(R.string.back_to_home),
                MusicScene.MENU,
                topBar = { BackTopBar(stringResource(R.string.mode_daily)) { nav.backTo(Routes.Home) } },
            ) {
                GoButton("14", stringResource(R.string.btn_start)) {
                    nav.navigate(Routes.DailyPlay) { popUpTo<Routes.DailyIntro> { inclusive = true } }
                }
            }
        }
        composable<Routes.DailyPlay> {
            BackHandler { nav.navigate(Routes.LeaveDaily) }
            Placeholder("14 · 06–09", stringResource(R.string.screen_14_play), stringResource(R.string.back_leave_daily), MusicScene.BOARD) {
                GoButton("15", stringResource(R.string.btn_bunch_done)) {
                    nav.navigate(Routes.DailyResult) { popUpTo<Routes.DailyPlay> { inclusive = true } }
                }
                GoButton("12", stringResource(R.string.btn_clear_9)) { nav.navigate(Routes.KikiDrops(Mode.DAILY)) }
            }
        }
        dialog<Routes.LeaveDaily>(dialogProperties = dialogProps) {
            DialogPlaceholder("14", stringResource(R.string.screen_14_leave), stringResource(R.string.back_close), overPlay = true) {
                GoButton("05", stringResource(R.string.btn_leave)) { nav.goHome() }
                GoButton("14", stringResource(R.string.btn_keep_playing)) { nav.popBackStack() }
            }
        }
        composable<Routes.DailyResult> {
            BackTo(nav, Routes.Home)
            Placeholder(
                "15",
                stringResource(R.string.screen_15),
                stringResource(R.string.back_to_home),
                MusicScene.MENU,
                topBar = { BackTopBar(stringResource(R.string.mode_daily)) { nav.backTo(Routes.Home) } },
            ) {
                GoButton("13", stringResource(R.string.btn_share)) {}
                GoButton("05", stringResource(R.string.btn_home)) { nav.goHome() }
            }
        }
        composable<Routes.DailyDone> {
            BackTo(nav, Routes.Home)
            Placeholder(
                "23b",
                stringResource(R.string.screen_23b),
                stringResource(R.string.back_to_home),
                MusicScene.MENU,
                topBar = { BackTopBar(stringResource(R.string.mode_daily)) { nav.backTo(Routes.Home) } },
            ) {
                GoButton("13", stringResource(R.string.btn_share_result)) {}
                GoButton("06", stringResource(R.string.btn_play_endless)) {
                    nav.navigate(PlayRoute(Mode.ENDLESS)) { popUpTo<Routes.DailyDone> { inclusive = true } }
                }
            }
        }

        // ---- 20 / 21 Settings, About ------------------------------------------------------------
        composable<Routes.Settings> {
            BackTo(nav, Routes.Home)
            Placeholder(
                "20a",
                stringResource(R.string.screen_20a),
                stringResource(R.string.back_to_home),
                MusicScene.MENU,
                topBar = { BackTopBar(stringResource(R.string.screen_20a)) { nav.backTo(Routes.Home) } },
            ) {
                GoButton("02a", stringResource(R.string.btn_replay_tutorial)) { nav.navigate(Routes.TutorialTap1) }
                GoButton("21", stringResource(R.string.btn_about)) { nav.navigate(Routes.About) }
                GoButton("20b", stringResource(R.string.btn_reset_progress)) { nav.navigate(Routes.ResetConfirm) }
            }
        }
        dialog<Routes.ResetConfirm>(dialogProperties = dialogProps) {
            DialogPlaceholder("20b", stringResource(R.string.screen_20b), stringResource(R.string.back_close)) {
                GoButton("20a", stringResource(R.string.btn_cancel)) { nav.popBackStack() }
                GoButton("20a", stringResource(R.string.btn_reset)) { nav.popBackStack() }
            }
        }
        composable<Routes.About> {
            BackTo(nav, Routes.Settings)
            Placeholder(
                "21",
                stringResource(R.string.screen_21),
                stringResource(R.string.back_to_settings),
                MusicScene.MENU,
                topBar = { BackTopBar(stringResource(R.string.screen_21)) { nav.backTo(Routes.Settings) } },
            ) {}
        }
    }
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

/**
 * Back goes to [target]. When [target] is right below, the system pop does it (and keeps the
 * predictive back animation); otherwise a handler pops to it, or replaces this screen with it.
 */
@Composable
private fun BackTo(nav: NavController, target: Any) {
    val targetBelow = remember { nav.previousBackStackEntry?.destination?.hasRoute(target::class) == true }
    BackHandler(enabled = !targetBelow) { nav.backTo(target) }
}

fun NavController.backTo(target: Any) {
    if (!popBackStack(target, inclusive = false)) {
        val current = currentBackStackEntry?.destination?.id ?: return
        navigate(target) { popUpTo(current) { inclusive = true } }
    }
}

/** Back to the Home already in the stack (it is the start destination), or a fresh Home. */
fun NavController.goHome() {
    if (!popBackStack(Routes.Home, inclusive = false)) {
        navigate(Routes.Home) { popUpTo(graph.id) { inclusive = true } }
    }
}

/** Bottom-nav switch: one copy of each tab above Home; Back from a tab returns to Home. */
fun NavController.goTab(tab: Tab) {
    val route: Any = when (tab) {
        Tab.PLAY -> return goHome()
        Tab.RECORDS -> Routes.Records
        Tab.CLOSET -> Routes.Closet
    }
    navigate(route) {
        popUpTo(Routes.Home) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * 12 "Keep going" (and Back there). Endless / Blitz / Reverse: back to the run below (N = 10), or
 * into one if 12 was opened alone. Daily Bunch: 12 shows after board 5, then 15.
 */
private fun NavController.keepGoing(mode: Mode) {
    if (mode == Mode.DAILY) {
        val dailyBelow = runCatching { getBackStackEntry<Routes.DailyPlay>() }.isSuccess
        navigate(Routes.DailyResult) {
            if (dailyBelow) popUpTo<Routes.DailyPlay> { inclusive = true } else popUpTo<Routes.KikiDrops> { inclusive = true }
        }
    } else if (previousBackStackEntry?.destination?.hasRoute(PlayRoute::class) == true) {
        popBackStack()
    } else {
        navigate(PlayRoute(mode)) { popUpTo<Routes.KikiDrops> { inclusive = true } }
    }
}
