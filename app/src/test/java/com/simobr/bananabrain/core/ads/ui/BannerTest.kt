package com.simobr.bananabrain.core.ads.ui

import android.app.Application
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.bananabrain.core.ads.AdGate
import com.simobr.bananabrain.core.ads.AdLog
import com.simobr.bananabrain.core.ads.FakeAdSdk
import com.simobr.bananabrain.core.designsystem.component.BannerSlot
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.core.domain.Logic
import com.simobr.bananabrain.core.domain.ads.AdPacing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Clock

/** 16 banner: no consent or a load error = slot height 0 (no empty box); the Ads log lines. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class BannerTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val logs = mutableListOf<String>()
    private val clock = Clock.systemDefaultZone()

    private fun vm(sdk: FakeAdSdk) = BannerViewModel(sdk, AdGate(AdPacing(Logic.ads, clock), clock), AdLog { logs += it })

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    @Test
    fun noConsent_neverVisible() {
        val vm = vm(FakeAdSdk(canRequest = false))
        idle()
        vm.onLoaded() // even a stray callback does not show it without consent
        idle()
        assertFalse(vm.visible.value)
        vm.decision.value?.let(vm::onDecision)
        assertEquals("show banner: blocked (ads not allowed by consent (canRequestAds false))", logs.last())
    }

    @Test
    fun loadError_notVisible_loaded_visible() {
        val vm = vm(FakeAdSdk(canRequest = true))
        vm.onRequest(360)
        vm.onFailed(3)
        idle()
        assertFalse(vm.visible.value)
        vm.onLoaded()
        idle()
        assertTrue(vm.visible.value)
        assertEquals(listOf("load banner: request (anchored adaptive, 360 dp)", "load banner: error code 3", "load banner: success"), logs)
    }

    @Test
    fun slot_hidden_is0High_evenWithItsPadding() {
        composeRule.setContent {
            BananaTheme(reduceMotion = true) {
                Column(Modifier.testTag("col")) {
                    BannerSlot(visible = false, modifier = Modifier.padding(12.dp)) { Box(Modifier.fillMaxWidth().height(50.dp)) }
                }
            }
        }
        assertEquals(0.dp, composeRule.onNodeWithTag("col").getBoundsInRoot().let { it.bottom - it.top })
    }

    @Test
    fun slot_visible_takesTheAdPlusPadding() {
        composeRule.setContent {
            BananaTheme(reduceMotion = true) {
                Column(Modifier.testTag("col")) {
                    BannerSlot(visible = true, modifier = Modifier.padding(12.dp)) { Box(Modifier.fillMaxWidth().height(50.dp)) }
                }
            }
        }
        assertEquals(74.dp, composeRule.onNodeWithTag("col").getBoundsInRoot().let { it.bottom - it.top })
    }
}
