package com.simobr.bananabrain.feature.play

import android.app.Application
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onParent
import androidx.compose.ui.unit.Dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.component.AdPlaceholder
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.core.domain.Logic
import com.simobr.bananabrain.core.domain.run.RunState
import com.simobr.bananabrain.feature.play.state.TimerSnapshot
import com.simobr.bananabrain.feature.play.state.toPlayUi
import com.simobr.bananabrain.feature.play.ui.PlayActions
import com.simobr.bananabrain.feature.play.ui.PlayScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 10 and 23d boxes against design/specs ([x,y wxh] in dp, ±1 dp), on the 360×800 frame. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-xxhdpi", application = Application::class)
class PlayLayoutTest {

    @get:Rule
    val rule = createComposeRule()

    private fun show(run: RunState) {
        val ui = run.toPlayUi(Logic.run, DesignBoard.extras)
        val t = TimerSnapshot(5_800, 11_600, Logic.run.pinkBelowFraction)
        rule.setContent {
            BananaTheme(reduceMotion = true) {
                PlayScreen(ui, { t }, PlayActions(), adMarker = {
                    AdPlaceholder(
                        label = stringResource(R.string.marker_rewarded_ad),
                        caption = stringResource(R.string.marker_rewarded_ad_steal),
                        modifier = Modifier.fillMaxWidth(),
                    )
                })
            }
        }
    }

    private fun SemanticsNodeInteraction.box(): Rect = getBoundsInRoot().let {
        Rect(it.left.v, it.top.v, it.right.v, it.bottom.v)
    }

    private val Dp.v: Float get() = value

    private val misses = mutableListOf<String>()

    private fun check() = assertEquals("boxes off spec", emptyList<String>(), misses)

    private fun assertBox(name: String, want: Rect, got: Rect, edges: String = "ltwh") {
        fun near(a: Float, b: Float) = kotlin.math.abs(a - b) <= 1f
        if (('l' in edges && !near(want.left, got.left)) || ('t' in edges && !near(want.top, got.top)) ||
            ('w' in edges && !near(want.width, got.width)) || ('h' in edges && !near(want.height, got.height))
        ) {
            misses += "$name want [${want.left},${want.top} ${want.width}x${want.height}] got [${got.left},${got.top} ${got.width}x${got.height}]"
        }
        println("LAYOUT $name want [${want.left},${want.top} ${want.width}x${want.height}] got [${got.left},${got.top} ${got.width}x${got.height}]")
    }

    private fun spec(x: Int, y: Int, w: Int, h: Int) = Rect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat())

    @Test
    fun steal10_sheetAndRows_atSpecPositions() {
        show(DesignBoard.recall().copy(stealSheetOpen = true))
        val title = rule.onAllNodesWithText("Steal his banana", useUnmergedTree = true)[1]
        assertBox("sheet", spec(0, 286, 360, 514), title.onParent().box())
        assertBox("info row", spec(23, 434, 314, 36), rule.onNodeWithText("Kiki stops", substring = true, useUnmergedTree = true).onParent().box(), "th")
        assertBox("Use 2 peels", spec(23, 484, 314, 60), rule.onNode(hasText("Use 2 peels") and hasClickAction()).box())
        assertBox("Watch an ad", spec(23, 558, 314, 60), rule.onNode(hasText("Watch an ad") and hasClickAction()).box())
        assertBox("REWARDED AD label", spec(135, 643, 91, 16), rule.onNodeWithText("REWARDED AD", useUnmergedTree = true).box(), "t")
        val notNow = rule.onNode(hasText("Not now") and hasClickAction()).box()
        assertBox("Not now", spec(138, 720, 84, 48), notNow, "th")
        check()
    }

    @Test
    fun leave23d_cardAndText_atSpecPositions() {
        show(DesignBoard.recall().copy(paused = true))
        val title = rule.onNodeWithText("Leave this run?", useUnmergedTree = true)
        assertBox("card", spec(24, 260, 312, 209), title.onParent().box())
        assertBox("title", spec(51, 287, 258, 31), title.box(), "lt")
        assertBox("body", spec(51, 332, 258, 48), rule.onNodeWithText("You're on", substring = true, useUnmergedTree = true).box(), "lt")
        assertBox("Keep playing", spec(145, 394, 164, 48), rule.onNode(hasText("Keep playing") and hasClickAction()).box())
        check()
    }

    /** 23d has no power-up bar: hidden while paused, and gone for TalkBack too (merged tree). */
    @Test
    fun leave23d_pausedPowerUpBar_notInTheAccessibilityTree() {
        show(DesignBoard.recall().copy(paused = true))
        assertEquals(0, rule.onAllNodesWithText("Steal his banana").fetchSemanticsNodes().size)
    }
}
