package com.simobr.bananabrain.feature.play

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.bananabrain.feature.play.ui.PlayLifecycle
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** LOGIC "app resumed": the run pauses on ON_PAUSE (Home, a call, split screen), not only ON_STOP. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class PlayLifecycleTest {

    @get:Rule
    val rule = createComposeRule()

    private class Owner : LifecycleOwner {
        val registry = LifecycleRegistry(this)
        override val lifecycle: Lifecycle get() = registry
    }

    @Test
    fun onPause_pauses_onceBeforeStop_resumeDoesNothing() {
        val owner = Owner()
        var paused = 0
        rule.runOnUiThread { owner.registry.currentState = Lifecycle.State.RESUMED }
        rule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                PlayLifecycle(onPaused = { paused++ })
            }
        }
        rule.waitForIdle()
        assertEquals("attaching while RESUMED does not pause", 0, paused)

        rule.runOnUiThread { owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE) }
        assertEquals("ON_PAUSE alone pauses (split screen, a call)", 1, paused)

        rule.runOnUiThread { owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP) }
        assertEquals("ON_STOP after it does not pause again", 1, paused)

        rule.runOnUiThread {
            owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
        // Coming back (also from the 12 Sharesheet) never resumes or skips anything by itself: 23d asks.
        assertEquals(1, paused)
    }
}
