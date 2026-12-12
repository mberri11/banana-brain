package com.simobr.bananabrain.shell

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.audio.MusicScene
import com.simobr.bananabrain.core.audio.Sfx
import com.simobr.bananabrain.core.haptics.HapticKind
import com.simobr.bananabrain.feature.consent.state.AdsExplainerNav
import com.simobr.bananabrain.feature.consent.state.AdsExplainerRoute
import com.simobr.bananabrain.feature.daily.state.DailyDoneRoute
import com.simobr.bananabrain.feature.daily.state.DailyIntroRoute
import com.simobr.bananabrain.feature.daily.state.DailyNav
import com.simobr.bananabrain.feature.daily.state.DailyResultRoute
import com.simobr.bananabrain.feature.modeunlock.state.ModeUnlockNav
import com.simobr.bananabrain.feature.onboarding.state.OnboardingNav
import com.simobr.bananabrain.feature.onboarding.state.OnboardingRoute
import com.simobr.bananabrain.feature.onboarding.state.TutorialNextRoute
import com.simobr.bananabrain.feature.onboarding.state.TutorialTapOneRoute
import com.simobr.bananabrain.feature.play.state.PlayExit
import com.simobr.bananabrain.feature.play.state.PlayRoute
import androidx.compose.runtime.LaunchedEffect
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.core.domain.model.Mode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import com.simobr.bananabrain.feature.home.state.HomeNav
import com.simobr.bananabrain.feature.home.state.HomeViewModel
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.reflect.KClass

/** The LOGIC Back table, route by route, through the real NavHost and a real system Back. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-xxhdpi", application = Application::class)
class BackTableTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var nav: NavHostController
    private var leftApp = 0
    private var playExit: ((PlayExit) -> Unit)? = null
    private var dailyNav: ((DailyNav) -> Unit)? = null
    private var playEndless: (() -> Unit)? = null
    private var closetPeels: (() -> Unit)? = null
    private var unlockNav: ((ModeUnlockNav) -> Unit)? = null
    private var homeNav: ((HomeNav) -> Unit)? = null
    private var onboardingNav: ((OnboardingNav) -> Unit)? = null
    private var explainerNav: ((AdsExplainerNav) -> Unit)? = null
    private val scenes = mutableListOf<MusicScene>()

    @Before
    fun setUp() {
        val feedback = object : Feedback {
            override fun uiTap() = Unit
            override fun setMusicScene(scene: MusicScene) {
                scenes += scene
            }

            override fun setStingPlaying(playing: Boolean) = Unit
            override fun event(sound: Sfx?, haptic: HapticKind?, rate: Float) = Unit
        }
        rule.setContent {
            BananaTheme(reduceMotion = true) {
                CompositionLocalProvider(LocalFeedback provides feedback) {
                    nav = rememberNavController()
                    // The real play screen needs Hilt; here a stand-in hands its exits to the test.
                    ShellNavHost(
                        nav,
                        leaveApp = { leftApp++ },
                        playContent = { _, onExit, onShown ->
                            LaunchedEffect(Unit) { onShown() }
                            playExit = onExit
                        },
                        // The real 14 / 15 / 23b need Hilt too: stand-ins hand their navigation to the test.
                        daily = DailyContent(
                            intro = { _, onNav, onShown ->
                                LaunchedEffect(Unit) { onShown() }
                                dailyNav = onNav
                            },
                            result = { _, onNav, onShown ->
                                LaunchedEffect(Unit) { onShown() }
                                dailyNav = onNav
                            },
                            done = { _, onNav, onEndless, onShown ->
                                LaunchedEffect(Unit) { onShown() }
                                dailyNav = onNav
                                playEndless = onEndless
                            },
                        ),
                        // 17 / 18 / 19 need Hilt as well.
                        shop = ShopContent(
                            closet = { onPeels, bottomBar, onShown ->
                                LaunchedEffect(Unit) { onShown() }
                                closetPeels = onPeels
                                bottomBar()
                            },
                            peels = { _ -> },
                            modeUnlock = { _, onNav -> unlockNav = onNav },
                        ),
                        // 05, 16, 20a, 20b, 21 and the licences need Hilt too.
                        menu = MenuContent(
                            home = { onNav, bottomBar, onShown ->
                                LaunchedEffect(Unit) { onShown() }
                                homeNav = onNav
                                bottomBar()
                            },
                            records = { bottomBar, onShown ->
                                LaunchedEffect(Unit) { onShown() }
                                bottomBar()
                            },
                            settings = { _, onShown -> LaunchedEffect(Unit) { onShown() } },
                            resetConfirm = { _, _ -> },
                            about = { _, _, onShown -> LaunchedEffect(Unit) { onShown() } },
                            licences = { _ -> },
                        ),
                        // 01 / 02a / 02b need Hilt as well.
                        onboarding = OnboardingContent(
                            onboarding = { onNav, onShown ->
                                LaunchedEffect(Unit) { onShown() }
                                onboardingNav = onNav
                            },
                            tapOne = { onNav, onShown ->
                                LaunchedEffect(Unit) { onShown() }
                                onboardingNav = onNav
                            },
                            next = { onNav, onShown ->
                                LaunchedEffect(Unit) { onShown() }
                                onboardingNav = onNav
                            },
                            adsExplainer = { onNav, onShown ->
                                LaunchedEffect(Unit) { onShown() }
                                explainerNav = onNav
                            },
                        ),
                    )
                }
            }
        }
        rule.waitForIdle()
    }

    private fun open(vararg routes: Any) {
        rule.runOnUiThread { routes.forEach { nav.navigate(it) } }
        rule.waitForIdle()
    }

    private fun back() {
        Espresso.pressBackUnconditionally()
        rule.waitForIdle()
    }

    private fun assertAt(route: KClass<*>) {
        val dest = nav.currentBackStackEntry?.destination
        assertTrue("at ${dest?.route}, expected ${route.simpleName}", dest?.hasRoute(route) == true)
    }

    private fun stack(): List<String?> = nav.currentBackStack.value.mapNotNull { it.destination.route }

    // ---- 01, 05: leave the app ------------------------------------------------------------------

    @Test
    fun home_atRoot_systemBackLeavesTheApp() {
        assertAt(Routes.Home::class)
        // No enabled callback: the system finishes the activity (predictive back-to-home).
        assertFalse(rule.activity.onBackPressedDispatcher.hasEnabledCallbacks())
    }

    @Test
    fun onboarding_leavesTheApp() {
        open(OnboardingRoute)
        back()
        assertEquals(1, leftApp)
    }

    // ---- 02, 03 ----------------------------------------------------------------------------------

    @Test
    fun tutorial02a_backTo01() {
        open(OnboardingRoute, TutorialTapOneRoute())
        back()
        assertAt(OnboardingRoute::class)
    }

    @Test
    fun tutorial02a_openedAlone_backStillGoesTo01() {
        open(TutorialTapOneRoute())
        back()
        assertAt(OnboardingRoute::class)
    }

    @Test
    fun tutorial02b_backTo02a() {
        open(OnboardingRoute, TutorialTapOneRoute(), TutorialNextRoute())
        back()
        assertAt(TutorialTapOneRoute::class)
    }

    @Test
    fun onboardingNav_showMe_next_done_03_thenHomeWithNothingBelow() {
        open(OnboardingRoute)
        rule.runOnUiThread { onboardingNav!!(OnboardingNav.Tutorial) }
        rule.waitForIdle()
        assertAt(TutorialTapOneRoute::class)
        rule.runOnUiThread { onboardingNav!!(OnboardingNav.Next) }
        rule.waitForIdle()
        assertAt(TutorialNextRoute::class)
        rule.runOnUiThread { onboardingNav!!(OnboardingNav.Done(replay = false)) }
        rule.waitForIdle()
        // First run: the tutorial's end goes to 03, then Home once consent is done.
        assertAt(AdsExplainerRoute::class)
        rule.runOnUiThread { explainerNav!!(AdsExplainerNav.Home) }
        rule.waitForIdle()
        assertAt(Routes.Home::class)
        assertEquals(1, nav.currentBackStack.value.count { it.destination.route != null && it.destination.hasRoute(Routes.Home::class) })
        assertTrue(nav.currentBackStack.value.none { it.destination.hasRoute(OnboardingRoute::class) })
    }

    @Test
    fun replay_fromSettings_backAndDoneReturnToSettings_02bBackTo02a() {
        open(Routes.Settings, TutorialTapOneRoute(replay = true))
        rule.runOnUiThread { onboardingNav!!(OnboardingNav.Next) }
        rule.waitForIdle()
        assertEquals(true, nav.currentBackStackEntry!!.toRoute<TutorialNextRoute>().replay)
        back()
        assertAt(TutorialTapOneRoute::class)
        back()
        assertAt(Routes.Settings::class)
        open(TutorialTapOneRoute(replay = true), TutorialNextRoute(replay = true))
        rule.runOnUiThread { onboardingNav!!(OnboardingNav.Done(replay = true)) }
        rule.waitForIdle()
        assertAt(Routes.Settings::class)
    }

    @Test
    fun skip_on01_goesTo03_thenHome() {
        open(OnboardingRoute)
        rule.runOnUiThread { onboardingNav!!(OnboardingNav.Done(replay = false)) }
        rule.waitForIdle()
        assertAt(AdsExplainerRoute::class)
        rule.runOnUiThread { explainerNav!!(AdsExplainerNav.Home) }
        rule.waitForIdle()
        assertAt(Routes.Home::class)
        assertTrue(nav.currentBackStack.value.none { it.destination.hasRoute(AdsExplainerRoute::class) || it.destination.hasRoute(OnboardingRoute::class) })
    }

    @Test
    fun replayDone_neverShows03() {
        open(Routes.Settings, TutorialTapOneRoute(replay = true), TutorialNextRoute(replay = true))
        rule.runOnUiThread { onboardingNav!!(OnboardingNav.Done(replay = true)) }
        rule.waitForIdle()
        assertAt(Routes.Settings::class)
        assertTrue(nav.currentBackStack.value.none { it.destination.hasRoute(AdsExplainerRoute::class) })
    }

    @Test
    fun adsExplainer03_backTo02a() {
        open(OnboardingRoute, TutorialTapOneRoute(), AdsExplainerRoute)
        back()
        assertAt(TutorialTapOneRoute::class)
        open(AdsExplainerRoute) // reached straight from 01 via Skip
        back()
        assertAt(TutorialTapOneRoute::class)
    }

    // ---- 06–10, 23d in a run: Back inside the run is PlayViewModelTest; here, where a run leads ---

    private fun exitPlay(exit: PlayExit) {
        rule.runOnUiThread { playExit!!(exit) }
        rule.waitForIdle()
    }

    @Test
    fun play_leaveOrNothingToLose_goesHome() {
        open(PlayRoute(Mode.ENDLESS))
        exitPlay(PlayExit.Home)
        assertAt(Routes.Home::class)
        assertEquals(1, stack().size)
    }

    // ---- 14, 15, 23b Daily (Back during the bunch and on its 12 is PlayViewModelTest) -------------

    private fun goDaily(to: DailyNav) {
        rule.runOnUiThread { dailyNav!!(to) }
        rule.waitForIdle()
    }

    @Test
    fun dailyIntro14_beforeStart_backHome() {
        open(DailyIntroRoute())
        back()
        assertAt(Routes.Home::class)
    }

    @Test
    fun dailyIntro14_start_playsTheDateOn_andLeaves14() {
        open(DailyIntroRoute())
        goDaily(DailyNav.Start("2026-12-03"))
        assertAt(PlayRoute::class)
        assertEquals(PlayRoute(Mode.DAILY, dateIso = "2026-12-03"), nav.currentBackStackEntry!!.toRoute<PlayRoute>())
        assertEquals(2, stack().size) // Home, the bunch
        assertEquals(MusicScene.BOARD, scenes.last())
    }

    @Test
    fun dailyBunchOver_15replacesIt_backHome() {
        open(DailyIntroRoute())
        goDaily(DailyNav.Start("2026-12-03"))
        exitPlay(PlayExit.DailyResult("2026-12-03"))
        assertAt(DailyResultRoute::class)
        assertEquals(DailyResultRoute("2026-12-03"), nav.currentBackStackEntry!!.toRoute<DailyResultRoute>())
        assertEquals(2, stack().size) // Home, 15: the bunch is gone
        assertEquals(MusicScene.MENU, scenes.last())
        back()
        assertAt(Routes.Home::class)
    }

    @Test
    fun dailyPlayedAlready_playScreenSends23b_backHome() {
        open(PlayRoute(Mode.DAILY, dateIso = "2026-12-03"))
        exitPlay(PlayExit.DailyDone("2026-12-03"))
        assertAt(DailyDoneRoute::class)
        assertEquals(2, stack().size)
        back()
        assertAt(Routes.Home::class)
    }

    @Test
    fun dailyIntro14_onAPlayedDay_becomes23b_and23bOnADayNotPlayed_becomes14() {
        open(DailyIntroRoute())
        goDaily(DailyNav.AlreadyPlayed("2026-12-03"))
        assertAt(DailyDoneRoute::class)
        assertEquals(2, stack().size)
        goDaily(DailyNav.NotPlayed("2026-12-03"))
        assertAt(DailyIntroRoute::class)
        assertEquals(2, stack().size)
    }

    @Test
    fun daily_topBarIcon_goesHome() {
        open(DailyResultRoute("2026-12-03"))
        goDaily(DailyNav.Home)
        assertAt(Routes.Home::class)
    }

    @Test
    fun dailyDone23b_playEndless_replaces23b() {
        open(DailyDoneRoute())
        rule.runOnUiThread { playEndless!!() }
        rule.waitForIdle()
        assertAt(PlayRoute::class)
        assertEquals(2, stack().size)
    }

    @Test
    fun results15_records16_closet17_dailyDone23b_backHome() {
        for (route in listOf(DailyResultRoute("2026-12-03"), Routes.Records, Routes.Closet, DailyDoneRoute())) {
            open(route)
            back()
            assertAt(Routes.Home::class)
        }
    }

    @Test
    fun tabs_recordsThenCloset_backReturnsToPlayTab() {
        rule.runOnUiThread {
            nav.goTab(Tab.RECORDS)
            nav.goTab(Tab.CLOSET)
        }
        rule.waitForIdle()
        back()
        assertAt(Routes.Home::class)
    }

    // ---- 18, 19, dialogs ---------------------------------------------------------------------

    @Test
    fun peels18_unlock19_backCloses() {
        open(Routes.PeelsSheet)
        back()
        assertAt(Routes.Home::class)
        open(Routes.ModeUnlock(Mode.BLITZ))
        back()
        assertAt(Routes.Home::class)
    }

    // ---- 17 Closet, 18 Peels sheet, 19 Mode unlock ------------------------------------------------

    @Test
    fun closet17_peelsChip_opens18_backClosesIt_backAgainToPlayTab() {
        open(Routes.Closet)
        rule.runOnUiThread { closetPeels!!() }
        rule.waitForIdle()
        assertAt(Routes.PeelsSheet::class)
        back()
        assertAt(Routes.Closet::class)
        back()
        assertAt(Routes.Home::class)
    }

    @Test
    fun modeUnlock19_getPeels_18replacesTheDialog_backHome() {
        open(Routes.ModeUnlock(Mode.BLITZ))
        rule.runOnUiThread { unlockNav!!(ModeUnlockNav.Peels) }
        rule.waitForIdle()
        assertAt(Routes.PeelsSheet::class)
        assertEquals(2, stack().size) // Home, 18
        back()
        assertAt(Routes.Home::class)
    }

    @Test
    fun modeUnlock19_unlockedOrNotNow_closes() {
        open(Routes.ModeUnlock(Mode.REVERSE))
        rule.runOnUiThread { unlockNav!!(ModeUnlockNav.Unlocked(Mode.REVERSE)) }
        rule.waitForIdle()
        assertAt(Routes.Home::class)
        open(Routes.ModeUnlock(Mode.BLITZ))
        rule.runOnUiThread { unlockNav!!(ModeUnlockNav.Close) }
        rule.waitForIdle()
        assertAt(Routes.Home::class)
    }

    // ---- 20, 21 --------------------------------------------------------------------------------

    @Test
    fun settings20a_backHome_reset20b_closes_about21_backToSettings() {
        open(Routes.Settings, Routes.ResetConfirm)
        back()
        assertAt(Routes.Settings::class)
        open(Routes.About)
        back()
        assertAt(Routes.Settings::class)
        back()
        assertAt(Routes.Home::class)
    }

    @Test
    fun licences_backToAbout() {
        open(Routes.Settings, Routes.About, Routes.Licences)
        back()
        assertAt(Routes.About::class)
    }

    @Test
    fun modeUnlock19_unlocked_homeComesBackWithTheModeSelected() {
        open(Routes.ModeUnlock(Mode.BLITZ))
        rule.runOnUiThread { unlockNav!!(ModeUnlockNav.Unlocked(Mode.BLITZ)) }
        rule.waitForIdle()
        assertAt(Routes.Home::class)
        assertEquals(Mode.BLITZ.name, nav.currentBackStackEntry!!.savedStateHandle.get<String>(HomeViewModel.KEY_SELECTED))
    }

    @Test
    fun home_routes_playDailyUnlockPeelsSettings() {
        rule.runOnUiThread { homeNav!!(HomeNav.Play(Mode.REVERSE)) }
        rule.waitForIdle()
        assertEquals(PlayRoute(Mode.REVERSE), nav.currentBackStackEntry!!.toRoute<PlayRoute>())
        back()
        for ((to, route) in listOf(
            HomeNav.Daily to DailyIntroRoute::class,
            HomeNav.Unlock(Mode.BLITZ) to Routes.ModeUnlock::class,
            HomeNav.Peels to Routes.PeelsSheet::class,
            HomeNav.Settings to Routes.Settings::class,
        )) {
            rule.runOnUiThread { nav.goHome() }
            rule.waitForIdle()
            rule.runOnUiThread { homeNav!!(to) }
            rule.waitForIdle()
            assertAt(route)
        }
    }

    @Test
    fun about21_openedAlone_backStillGoesToSettings() {
        open(Routes.About)
        back()
        assertAt(Routes.Settings::class)
    }

    // ---- music scenes ------------------------------------------------------------------------

    @Test
    fun music_menuOnHome_boardOnPlay() {
        assertEquals(MusicScene.MENU, scenes.last())
        open(PlayRoute(Mode.ENDLESS))
        assertEquals(MusicScene.BOARD, scenes.last())
    }

    @Test
    fun music_everyNonPlayScreenAsksForMenu_playScreensForBoard() {
        for (entry in ShellScreens.all) {
            rule.runOnUiThread { ShellScreens.open(nav, entry) }
            rule.waitForIdle()
            val onBoard = entry.path.any { it is PlayRoute }
            // The screen under a sheet / dialog is the last one that set a scene.
            val expected = if (onBoard) MusicScene.BOARD else MusicScene.MENU
            assertEquals(entry.key, expected, scenes.last()) // the scene now in force
        }
        assertFalse(MusicScene.OFF in scenes)
    }

    @Test
    fun everyShellScreenEntry_opens() {
        for (entry in ShellScreens.all) {
            rule.runOnUiThread { ShellScreens.open(nav, entry) }
            rule.waitForIdle()
            val last = entry.path.lastOrNull() ?: Routes.Home
            assertAt(last::class)
        }
    }
}
