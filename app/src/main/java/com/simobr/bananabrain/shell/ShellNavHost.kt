package com.simobr.bananabrain.shell

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.ViewModelStoreOwner
import com.simobr.bananabrain.feature.about.ui.AboutDestination
import com.simobr.bananabrain.feature.about.ui.LicencesScreen
import com.simobr.bananabrain.feature.home.state.HomeNav
import com.simobr.bananabrain.feature.home.state.HomeViewModel
import com.simobr.bananabrain.feature.home.ui.HomeDestination
import com.simobr.bananabrain.feature.records.ui.RecordsDestination
import com.simobr.bananabrain.feature.settings.ui.ResetConfirmDestination
import com.simobr.bananabrain.feature.settings.ui.SettingsDestination
import com.simobr.bananabrain.feature.settings.ui.SettingsNav
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.toRoute
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import com.simobr.bananabrain.feature.consent.state.AdsExplainerNav
import com.simobr.bananabrain.feature.consent.state.AdsExplainerRoute
import com.simobr.bananabrain.feature.consent.ui.AdsExplainerDestination
import com.simobr.bananabrain.feature.onboarding.state.OnboardingNav
import com.simobr.bananabrain.feature.onboarding.state.OnboardingRoute
import com.simobr.bananabrain.feature.onboarding.state.TutorialNextRoute
import com.simobr.bananabrain.feature.onboarding.state.TutorialTapOneRoute
import com.simobr.bananabrain.feature.onboarding.ui.OnboardingDestination
import com.simobr.bananabrain.feature.onboarding.ui.TutorialNextDestination
import com.simobr.bananabrain.feature.onboarding.ui.TutorialTapOneDestination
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
 * 01, 02a, 02b and 03. Real ones by default; the shell's Back-table test hands in stand-ins (the real
 * ones need Hilt ViewModels).
 */
class OnboardingContent(
    val onboarding: @Composable (onNav: (OnboardingNav) -> Unit, onShown: () -> Unit) -> Unit =
        { onNav, onShown -> OnboardingDestination(onNav, onShown) },
    val tapOne: @Composable (onNav: (OnboardingNav) -> Unit, onShown: () -> Unit) -> Unit =
        { onNav, onShown -> TutorialTapOneDestination(onNav, onShown) },
    val next: @Composable (onNav: (OnboardingNav) -> Unit, onShown: () -> Unit) -> Unit =
        { onNav, onShown -> TutorialNextDestination(onNav, onShown) },
    val adsExplainer: @Composable (onNav: (AdsExplainerNav) -> Unit, onShown: () -> Unit) -> Unit =
        { onNav, onShown -> AdsExplainerDestination(onNav, onShown) },
)

/**
 * 05, 16, 20a, 20b, 21 and the licences list. Real ones by default; the shell's Back-table test
 * hands in stand-ins (the real ones need Hilt ViewModels).
 */
class MenuContent(
    val home: @Composable (onNav: (HomeNav) -> Unit, bottomBar: @Composable () -> Unit, onShown: () -> Unit) -> Unit =
        { onNav, bottomBar, onShown -> HomeDestination(onNav, bottomBar, onShown) },
    val records: @Composable (bottomBar: @Composable () -> Unit, onShown: () -> Unit) -> Unit =
        { bottomBar, onShown -> RecordsDestination(bottomBar, onShown) },
    val settings: @Composable (nav: SettingsNav, onShown: () -> Unit) -> Unit =
        { nav, onShown -> SettingsDestination(nav, onShown) },
    val resetConfirm: @Composable (settingsEntry: ViewModelStoreOwner, onClose: () -> Unit) -> Unit =
        { entry, onClose -> ResetConfirmDestination(entry, onClose) },
    val about: @Composable (onBack: () -> Unit, onLicences: () -> Unit, onShown: () -> Unit) -> Unit =
        { onBack, onLicences, onShown -> AboutDestination(onBack, onLicences, onShown) },
    val licences: @Composable (onBack: () -> Unit) -> Unit = { onBack -> LicencesScreen(onBack) },
)

/**
 * Every route of the design with its LOGIC Back behaviour. [leaveApp] finishes the activity
 * (01 and Home when something is under them; at the root they let the system go home so the
 * predictive back-to-home animation plays). [startDestination]: 01 on a first launch, else Home.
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
    menu: MenuContent = remember { MenuContent() },
    onboarding: OnboardingContent = remember { OnboardingContent() },
    startDestination: Any = Routes.Home,
) {
    val nav = navController
    NavHost(nav, startDestination = startDestination, modifier = modifier) {
        // ---- 01–03 first run -------------------------------------------------------------------
        composable<OnboardingRoute> {
            // First launch: 01 is the root and the system leaves the app (predictive back-to-home).
            val hasBelow = remember { nav.previousBackStackEntry != null }
            BackHandler(enabled = hasBelow) { leaveApp() }
            val feedback = LocalFeedback.current
            onboarding.onboarding({ nav.onboardingNav(it, replay = false) }, { feedback.setMusicScene(MusicScene.MENU) })
        }
        composable<TutorialTapOneRoute>(
            // 02a → 02b swaps at once: 02b turns the same board (1 peels, the others flip).
            exitTransition = { if (targetState.destination.hasRoute(TutorialNextRoute::class)) ExitTransition.None else null },
            popEnterTransition = { if (initialState.destination.hasRoute(TutorialNextRoute::class)) EnterTransition.None else null },
        ) { entry ->
            val replay = entry.toRoute<TutorialTapOneRoute>().replay
            // LOGIC: 02a → 01. A replay from Settings goes back to Settings (01 is not in the stack).
            if (!replay) BackTo(nav, OnboardingRoute)
            val feedback = LocalFeedback.current
            onboarding.tapOne({ nav.onboardingNav(it, replay) }, { feedback.setMusicScene(MusicScene.MENU) })
        }
        composable<TutorialNextRoute>(
            enterTransition = { if (initialState.destination.hasRoute(TutorialTapOneRoute::class)) EnterTransition.None else null },
            popExitTransition = { if (targetState.destination.hasRoute(TutorialTapOneRoute::class)) ExitTransition.None else null },
        ) { entry ->
            val replay = entry.toRoute<TutorialNextRoute>().replay
            // LOGIC: 02b → 02a ("restarts the tutorial board").
            BackTo(nav, TutorialTapOneRoute(replay))
            val feedback = LocalFeedback.current
            onboarding.next({ nav.onboardingNav(it, replay) }, { feedback.setMusicScene(MusicScene.MENU) })
        }
        composable<AdsExplainerRoute> {
            // 03 caption: Back → 02a. 04 is Google's form over 03; its Back is Google's.
            BackTo(nav, TutorialTapOneRoute())
            val feedback = LocalFeedback.current
            onboarding.adsExplainer(
                { to ->
                    when (to) {
                        // Consent done (or not needed, or failed): Home; the stack is cleared.
                        AdsExplainerNav.Home -> nav.goHome()
                    }
                },
                { feedback.setMusicScene(MusicScene.MENU) },
            )
        }

        // ---- 05 Home + tabs ----------------------------------------------------------------------
        composable<Routes.Home> {
            // At the root the system handles Back (leave the app, predictive back-to-home).
            val hasBelow = remember { nav.previousBackStackEntry != null }
            BackHandler(enabled = hasBelow) { leaveApp() }
            val feedback = LocalFeedback.current
            menu.home(
                { to ->
                    when (to) {
                        is HomeNav.Play -> nav.navigate(PlayRoute(to.mode))
                        // 14 opens 23b instead when today's bunch is played.
                        HomeNav.Daily -> nav.navigate(DailyIntroRoute())
                        is HomeNav.Unlock -> nav.navigate(Routes.ModeUnlock(to.mode))
                        HomeNav.Peels -> nav.navigate(Routes.PeelsSheet)
                        HomeNav.Settings -> nav.navigate(Routes.Settings)
                    }
                },
                { TabsBar(Tab.PLAY) { nav.goTab(it) } },
                { feedback.setMusicScene(MusicScene.MENU) },
            )
        }
        composable<Routes.Records> {
            BackTo(nav, Routes.Home)
            val feedback = LocalFeedback.current
            menu.records(
                { TabsBar(Tab.RECORDS) { nav.goTab(it) } },
                { feedback.setMusicScene(MusicScene.MENU) },
            )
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
                    // Home selects the unlocked mode; the dialog closes.
                    is ModeUnlockNav.Unlocked -> {
                        nav.homeEntryOrNull()?.savedStateHandle?.set(HomeViewModel.KEY_SELECTED, to.mode.name)
                        nav.popBackStack()
                    }
                    ModeUnlockNav.Close -> nav.popBackStack()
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
            val feedback = LocalFeedback.current
            menu.settings(
                SettingsNav(
                    back = { nav.backTo(Routes.Home) },
                    // Replay: 02a → 02b → back here; touches neither onboarded nor any data.
                    replayTutorial = { nav.navigate(TutorialTapOneRoute(replay = true)) },
                    about = { nav.navigate(Routes.About) },
                    reset = { nav.navigate(Routes.ResetConfirm) },
                ),
                { feedback.setMusicScene(MusicScene.MENU) },
            )
        }
        // 20b draws its own ink scrim over 20a and shares 20a's ViewModel; Back closes it (= Cancel).
        dialog<Routes.ResetConfirm>(dialogProperties = dialogProps) {
            ClearDialogDim()
            val settingsEntry = remember(it) { nav.getBackStackEntry<Routes.Settings>() }
            menu.resetConfirm(settingsEntry) { nav.popBackStack() }
        }
        composable<Routes.About> {
            BackTo(nav, Routes.Settings)
            val feedback = LocalFeedback.current
            menu.about(
                { nav.backTo(Routes.Settings) },
                { nav.navigate(Routes.Licences) },
                { feedback.setMusicScene(MusicScene.MENU) },
            )
        }
        composable<Routes.Licences> {
            BackTo(nav, Routes.About)
            menu.licences { nav.backTo(Routes.About) }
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

/** Home's back-stack entry (it is the start destination), or null when it is not in the stack. */
private fun NavController.homeEntryOrNull() = try {
    getBackStackEntry<Routes.Home>()
} catch (_: IllegalArgumentException) {
    null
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
 * 01 / 02 navigation. Show me → 02a; tapped 1 → 02b (same replay); Done: the first launch goes
 * to 03 (then Home, the stack cleared: Back there leaves the app); a replay goes back to
 * Settings and never shows 03.
 */
private fun NavController.onboardingNav(to: OnboardingNav, replay: Boolean) {
    when (to) {
        OnboardingNav.Tutorial -> navigate(TutorialTapOneRoute(replay = false))
        OnboardingNav.Next -> navigate(TutorialNextRoute(replay))
        is OnboardingNav.Done -> if (to.replay) backTo(Routes.Settings) else navigate(AdsExplainerRoute)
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
