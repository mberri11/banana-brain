package com.simobr.bananabrain.shell

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.audio.MusicScene
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.core.domain.model.Mode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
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
    private val scenes = mutableListOf<MusicScene>()

    @Before
    fun setUp() {
        val feedback = object : Feedback {
            override fun uiTap() = Unit
            override fun setMusicScene(scene: MusicScene) {
                scenes += scene
            }

            override fun setStingPlaying(playing: Boolean) = Unit
        }
        rule.setContent {
            BananaTheme(reduceMotion = true) {
                CompositionLocalProvider(LocalFeedback provides feedback) {
                    nav = rememberNavController()
                    ShellNavHost(nav, leaveApp = { leftApp++ })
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
        open(Routes.Onboarding)
        back()
        assertEquals(1, leftApp)
    }

    // ---- 02, 03 ----------------------------------------------------------------------------------

    @Test
    fun tutorial02a_backTo01() {
        open(Routes.Onboarding, Routes.TutorialTap1)
        back()
        assertAt(Routes.Onboarding::class)
    }

    @Test
    fun tutorial02a_openedAlone_backStillGoesTo01() {
        open(Routes.TutorialTap1)
        back()
        assertAt(Routes.Onboarding::class)
    }

    @Test
    fun tutorial02b_backTo02a() {
        open(Routes.Onboarding, Routes.TutorialTap1, Routes.TutorialNext)
        back()
        assertAt(Routes.TutorialTap1::class)
    }

    @Test
    fun adsExplainer03_backTo02a() {
        open(Routes.Onboarding, Routes.TutorialTap1, Routes.AdsExplainer)
        back()
        assertAt(Routes.TutorialTap1::class)
        open(Routes.AdsExplainer) // reached straight from 01 via Skip
        back()
        assertAt(Routes.TutorialTap1::class)
    }

    // ---- 06–10, 23d in a run -----------------------------------------------------------------

    @Test
    fun play_backAsksLeaveThisRun23d() {
        for (mode in listOf(Mode.ENDLESS, Mode.BLITZ, Mode.REVERSE)) {
            open(Routes.Play(mode))
            back()
            assertAt(Routes.LeaveRun::class)
            back() // 23d: Back closes it (= Keep playing)
            assertAt(Routes.Play::class)
            rule.runOnUiThread { nav.goHome() }
            rule.waitForIdle()
        }
    }

    @Test
    fun play_nothingToLose_backGoesHome() {
        open(Routes.Play(Mode.ENDLESS))
        rule.onNode(isToggleable()).performClick().assertIsOn()
        back()
        assertAt(Routes.Home::class)
    }

    @Test
    fun stealSheet10_backClosesIt() {
        open(Routes.Play(Mode.ENDLESS), Routes.StealSheet)
        back()
        assertAt(Routes.Play::class)
    }

    // ---- 11, 12 ----------------------------------------------------------------------------------

    @Test
    fun gameOver11_backSavesAndGoesHome() {
        open(Routes.Play(Mode.ENDLESS))
        rule.runOnUiThread { nav.navigate(Routes.GameOver(Mode.ENDLESS)) { popUpTo<Routes.Play> { inclusive = true } } }
        rule.waitForIdle()
        back()
        assertAt(Routes.Home::class)
        assertEquals(1, stack().size)
    }

    @Test
    fun kikiDrops12_backIsKeepGoing_backToTheRun() {
        open(Routes.Play(Mode.ENDLESS), Routes.KikiDrops(Mode.ENDLESS))
        back()
        assertAt(Routes.Play::class)
    }

    @Test
    fun kikiDrops12_inDaily_backIsKeepGoing_toTheResult15() {
        open(Routes.DailyPlay, Routes.KikiDrops(Mode.DAILY))
        back()
        assertAt(Routes.DailyResult::class)
        back()
        assertAt(Routes.Home::class)
    }

    // ---- 14, 15, 23b Daily -----------------------------------------------------------------------

    @Test
    fun dailyIntro14_beforeStart_backHome() {
        open(Routes.DailyIntro)
        back()
        assertAt(Routes.Home::class)
    }

    @Test
    fun dailyInProgress_backConfirmsLeave_dialogBackCloses() {
        open(Routes.DailyPlay)
        back()
        assertAt(Routes.LeaveDaily::class)
        back()
        assertAt(Routes.DailyPlay::class)
    }

    @Test
    fun results15_records16_closet17_dailyDone23b_backHome() {
        for (route in listOf(Routes.DailyResult, Routes.Records, Routes.Closet, Routes.DailyDone)) {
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
    fun about21_openedAlone_backStillGoesToSettings() {
        open(Routes.About)
        back()
        assertAt(Routes.Settings::class)
    }

    // ---- music scenes ------------------------------------------------------------------------

    @Test
    fun music_menuOnHome_boardOnPlay() {
        assertEquals(MusicScene.MENU, scenes.last())
        open(Routes.Play(Mode.ENDLESS))
        assertEquals(MusicScene.BOARD, scenes.last())
        open(Routes.StealSheet) // a sheet keeps the board's scene
        assertEquals(MusicScene.BOARD, scenes.last())
    }

    @Test
    fun music_everyNonPlayScreenAsksForMenu_playScreensForBoard() {
        for (entry in ShellScreens.all) {
            rule.runOnUiThread { ShellScreens.open(nav, entry) }
            rule.waitForIdle()
            val onBoard = entry.path.any { it is Routes.Play || it == Routes.DailyPlay }
            // The screen under a sheet / dialog is the last one that set a scene.
            val expected = if (onBoard && entry.path.last() !is Routes.KikiDrops) MusicScene.BOARD else MusicScene.MENU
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
