package com.simobr.bananabrain.share

import android.app.Application
import android.os.Looper
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.audio.MusicScene
import com.simobr.bananabrain.core.audio.Sfx
import com.simobr.bananabrain.core.data.DataTestEnv
import com.simobr.bananabrain.core.data.MutableClock
import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.domain.Logic
import com.simobr.bananabrain.core.domain.daily.DailyBoard
import com.simobr.bananabrain.core.domain.economy.Purchase
import com.simobr.bananabrain.core.haptics.HapticKind
import com.simobr.bananabrain.feature.daily.state.DailyResultRoute
import com.simobr.bananabrain.feature.daily.state.DailyResultViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.ZoneId
import java.time.ZonedDateTime

/** P09: 15's Kiki and the 13b Daily share card wear the equipped outfit (read from Unlocks). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class DailyShareOutfitTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val env by lazy {
        DataTestEnv(tmp.root, MutableClock.at(ZonedDateTime.of(2026, 12, 11, 10, 0, 0, 0, ZoneId.of("Africa/Casablanca"))))
    }
    private val feedback = object : Feedback {
        override fun uiTap() = Unit
        override fun setMusicScene(scene: MusicScene) = Unit
        override fun setStingPlaying(playing: Boolean) = Unit
        override fun event(sound: Sfx?, haptic: HapticKind?, rate: Float) = Unit
    }

    @After
    fun tearDown() = env.close()

    @Test
    fun dailyResult_shareCard_wearsTheEquippedOutfit() {
        val date = "2026-12-11"
        runBlocking {
            env.fund(8)
            env.ledger.spend(Purchase.Outfit("sunglasses"))
            env.unlocks.equip("sunglasses")
            env.dailyRecorder.start(date)
            Logic.rules.run.dailyBoards.forEachIndexed { i, n ->
                env.dailyRecorder.saveBoard(date, DailyBoard(i, n, cleared = true, ms = 4_000))
            }
        }
        val vm = DailyResultViewModel(
            DailyResultRoute(date), Logic.rules, env.dailyRecorder, env.daily, env.unlocks, env.clock, feedback,
        )
        val end = System.currentTimeMillis() + 5_000
        while (vm.ui.value == null && System.currentTimeMillis() < end) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(5)
        }
        val ui = checkNotNull(vm.ui.value)
        assertEquals(KikiOutfit.Sunglasses, ui.outfit)
        assertEquals(KikiOutfit.Sunglasses, ui.share.outfit)
    }
}
