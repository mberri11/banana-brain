package com.simobr.bananabrain.share

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.bananabrain.core.designsystem.component.DailyShareCard
import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.designsystem.component.ShareCard
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.share.OffscreenCapture
import com.simobr.bananabrain.core.share.ShareCardExport
import com.simobr.bananabrain.feature.daily.DailyFixtures
import com.simobr.bananabrain.feature.daily.ui.dailyShareCardText
import com.simobr.bananabrain.feature.daily.ui.shareMarks
import com.simobr.bananabrain.feature.play.state.KikiDropsUi
import com.simobr.bananabrain.feature.play.ui.shareCardText
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/**
 * Both share cards (13a, 13b) draw Kiki in the outfit they are given: the same card exported
 * with no outfit and with the Crown differs. (The screens hand them the equipped outfit:
 * EquippedOutfitTest.) The Crown PNGs go to
 * app/build/share-card/ to look at.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-mdpi", application = Application::class)
class ShareCardOutfitTest {

    @get:Rule
    val rule = createComposeRule()

    private fun ImageBitmap.pixels(): IntArray {
        val map = toPixelMap()
        return IntArray(width * height) { i -> map[i % width, i / width].hashCode() }
    }

    @Test
    fun card13a_drawsTheGivenOutfit() {
        val win = KikiDropsUi(Mode.ENDLESS, you = 10, kiki = 9, reward = 5, date = LocalDate.of(2026, 11, 29))
        assertOutfitShows("13a_share-card-i-beat-kiki_crown.png") { outfit -> ShareCard(shareCardText(win), outfit) }
    }

    @Test
    fun card13b_drawsTheGivenOutfit() {
        val share = DailyFixtures.share()
        assertOutfitShows("13b_share-card-daily-bunch_crown.png") { outfit ->
            DailyShareCard(dailyShareCardText(share), shareMarks(share), outfit)
        }
    }

    private fun assertOutfitShows(file: String, card: @Composable (KikiOutfit) -> Unit) {
        var outfit by mutableStateOf(KikiOutfit.None)
        var layer: GraphicsLayer? = null
        rule.setContent {
            BananaTheme(reduceMotion = true) {
                val l = rememberGraphicsLayer()
                layer = l
                Box(Modifier.fillMaxSize()) { OffscreenCapture(l) { card(outfit) } }
            }
        }
        fun grab(): ImageBitmap {
            rule.waitForIdle()
            rule.onRoot().captureToImage()
            var image: ImageBitmap? = null
            rule.runOnUiThread { image = runBlocking { layer!!.toImageBitmap() } }
            return image!!
        }
        val none = grab()
        rule.runOnUiThread { outfit = KikiOutfit.Crown }
        val crown = grab()
        assertEquals(1080, crown.width)
        assertEquals(1920, crown.height)
        assertNotEquals("the card ignores the outfit", none.pixels().toList(), crown.pixels().toList())
        ShareCardExport.writePng(crown, File("build/share-card/$file"))
    }
}
