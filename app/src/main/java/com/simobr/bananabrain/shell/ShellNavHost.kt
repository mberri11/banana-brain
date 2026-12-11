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
import com.simobr.bananabrain.core.designsystem.component.ClearDialogDim
import com.simobr.bananabrain.feature.closet.ui.ClosetDestination
import com.simobr.bananabrain.feature.daily.state.DailyDoneRoute
import com.simobr.bananabrain.feature.daily.state.DailyIntroRoute
import com.simobr.bananabrain.feature.daily.state.DailyNav
import com.simobr.bananabrain.feature.daily.state.DailyResultRoute
import com.simobr.bananabrain.feature.daily.ui.DailyDoneDestination
import com.simobr.bananabrain.feature.daily.ui.DailyIntroDestination
import com.simobr.bananabrain.feature.daily.ui.DailyResultDestination
import com.simobr.bananabrain.feature.modeunlock.state.ModeUnlockNav
import com.simobr.bananabrain.feature.modeunlock.ui.ModeUnlockDestination
import com.simobr.bananabrain.feature.peels.ui.PeelsSheetDestination
import com.simobr.bananabrain.feature.play.state.PlayExit
import com.simobr.bananabrain.feature.play.state.PlayRoute
import com.simobr.bananabrain.feature.play.ui.PlayDestination

/** Peels shown on placeholder chips until the real screens read the ledger. */
private const val PLACEHOLDER_PEELS = 0

private val dialogProps = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)

/**
 * The 14 / 15 / 23b destinations. Real ones by default; the shell's Back-table test hands in
 * stand-ins (the real ones need Hilt ViewModels).
 */
class DailyContent(
    val intro: @Composable (route: DailyIntroRoute, onNav: (DailyNav) -> Unit, onShown: () -> Unit) -> Unit =
        { route, onNav, onShown -> DailyIntroDestination(route, onNav, onShown) },
    val result: @Composable (route: DailyResultRoute, onNav: (DailyNav) -> Unit, onShown: () -> Unit) -> Unit =
        { route, onNav, onShown -> DailyResultDestination(route, onNav, onShown) },
    val done: @Composable (route: DailyDoneRoute, onNav: (DailyNav) -> Unit, onPlayEndless: () -> Unit, onShown: () -> Unit) -> Unit =
        { route, onNav, onPlayEndless, onShown -> DailyDoneDestination(route, onNav, onPlayEndless, onShown) },
)

/**
 * 17, 18 and 19. Real ones by default; the shell's Back-table test hands in stand-ins (the real
 * ones need Hilt ViewModels).
 */
class ShopContent(
    val closet: @Composable (onPeels: () -> Unit, bottomBar: @Composable () -> Unit, onShown: () -> Unit) -> Unit =
        { onPeels, bottomBar, onShown -> ClosetDestination(onPeels, bottomBar, onShown) },
    val peels: @Composable (onDismiss: () -> Unit) -> Unit = { onDismiss -> PeelsSheetDestination(onDismiss) },
    val modeUnlock: @Composable (mode: Mode, onNav: (ModeUnlockNav) -> Unit) -> Unit =
        { mode, onNav -> ModeUnlockDestination(mode, onNav) },
)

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
    daily: DailyContent = remember { DailyContent() },
    shop: ShopContent = remember { ShopContent() },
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
                // The Daily chip (P10) opens 14; a day already played shows 23b instead (and 23b → 14 when not).
                GoButton("14", stringResource(R.string.mode_daily)) { nav.navigate(DailyIntroRoute()) }
                GoButton("23b", stringResource(R.string.screen_23b)) { nav.navigate(DailyDoneRoute()) }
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
            // Back → the Play tab (Home); with the buy dialog open, Back closes the dialog first.
            BackTo(nav, Routes.Home)
            val feedback = LocalFeedback.current
            shop.closet(
                {
                    feedback.uiTap()
                    nav.navigate(Routes.PeelsSheet)
                },
                { TabsBar(Tab.CLOSET) { nav.goTab(it) } },
                { feedback.setMusicScene(MusicScene.MENU) },
            )
        }
        // 18 and 19 draw their own ink scrim over the screen below; Back closes them.
        dialog<Routes.PeelsSheet>(dialogProperties = dialogProps) {
            ClearDialogDim()
            shop.peels { nav.popBackStack() }
        }
        dialog<Routes.ModeUnlock>(dialogProperties = dialogProps) { entry ->
            ClearDialogDim()
            shop.modeUnlock(entry.toRoute<Routes.ModeUnlock>().mode) { to ->
                when (to) {
                    // Home selects the unlocked mode (P10); the dialog closes.
                    is ModeUnlockNav.Unlocked, ModeUnlockNav.Close -> nav.popBackStack()
                    ModeUnlockNav.Peels -> nav.navigate(Routes.PeelsSheet) { popUpTo<Routes.ModeUnlock> { inclusive = true } }
                }
            }
        }

        // ---- 06–12 a run, and the Daily's boards (11 and 12 are drawn by the play screen) -------
        composable<PlayRoute> { entry ->
            val feedback = LocalFeedback.current
            playContent(
                entry.toRoute<PlayRoute>(),
                { exit ->
                    when (exit) {
                        PlayExit.Home -> nav.goHome()
                        // 15 replaces the bunch: Back there goes Home, never into the bunch again.
                        is PlayExit.DailyResult -> nav.navigate(DailyResultRoute(exit.dateIso)) {
                            popUpTo<PlayRoute> { inclusive = true }
                        }
                        is PlayExit.DailyDone -> nav.navigate(DailyDoneRoute(exit.dateIso)) {
                            popUpTo<PlayRoute> { inclusive = true }
                        }
                    }
                },
                { feedback.setMusicScene(MusicScene.BOARD) },
            )
        }

        // ---- 14 / 15 / 23b Daily Bunch ----------------------------------------------------------
        composable<DailyIntroRoute> { entry ->
            BackTo(nav, Routes.Home)
            val feedback = LocalFeedback.current
            daily.intro(
                entry.toRoute<DailyIntroRoute>(),
                { nav.dailyNav(it) },
                { feedback.setMusicScene(MusicScene.MENU) },
            )
        }
        composable<DailyResultRoute> { entry ->
            BackTo(nav, Routes.Home)
            val feedback = LocalFeedback.current
            daily.result(
                entry.toRoute<DailyResultRoute>(),
                { nav.dailyNav(it) },
                { feedback.setMusicScene(MusicScene.MENU) },
            )
        }
        composable<DailyDoneRoute> { entry ->
            BackTo(nav, Routes.Home)
            val feedback = LocalFeedback.current
            daily.done(
                entry.toRoute<DailyDoneRoute>(),
                { nav.dailyNav(it) },
                {
                    feedback.uiTap()
                    nav.navigate(PlayRoute(Mode.ENDLESS)) { popUpTo<DailyDoneRoute> { inclusive = true } }
                },
                { feedback.setMusicScene(MusicScene.MENU) },
            )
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
 * Daily navigation: Start → the bunch's boards (14 leaves the stack: Back during the bunch asks,
 * then goes Home); 14 on a played day → 23b, 23b on a day not played → 14 (each replaces the
 * other); the top-bar icon → Home.
 */
private fun NavController.dailyNav(to: DailyNav) {
    when (to) {
        is DailyNav.Start -> navigate(PlayRoute(Mode.DAILY, dateIso = to.dateIso)) { popUpTo<DailyIntroRoute> { inclusive = true } }
        is DailyNav.AlreadyPlayed -> navigate(DailyDoneRoute(to.dateIso)) { popUpTo<DailyIntroRoute> { inclusive = true } }
        is DailyNav.NotPlayed -> navigate(DailyIntroRoute(to.dateIso)) { popUpTo<DailyDoneRoute> { inclusive = true } }
        DailyNav.Home -> goHome()
    }
}
