package com.simobr.bananabrain.feature.play

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.designsystem.component.ShareCard
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.share.OffscreenCapture
import com.simobr.bananabrain.core.share.ShareCardExport
import com.simobr.bananabrain.feature.play.state.KikiDropsUi
import com.simobr.bananabrain.feature.play.ui.shareCardText
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/**
 * 13a: the share card through the app's own export path (off-screen GraphicsLayer → ImageBitmap
 * → PNG), written to app/build/share-card/ to look at. The phone's density does not matter: the
 * card is drawn at 3 px per dp, so it is 1080 × 1920 px. mdpi here on purpose.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-mdpi", application = Application::class)
class ShareCardTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun card13a_renders1080x1920_png() {
        var layer: GraphicsLayer? = null
        val win = KikiDropsUi(Mode.ENDLESS, you = 10, kiki = 9, reward = 5, date = LocalDate.of(2026, 11, 29))
        rule.setContent {
            BananaTheme(reduceMotion = true) {
                val l = rememberGraphicsLayer()
                layer = l
                // As on 12: the capture sits in a full screen and draws nothing of its own on it.
                Box(Modifier.fillMaxSize()) { OffscreenCapture(l) { ShareCard(shareCardText(win), KikiOutfit.None) } }
            }
        }
        rule.waitForIdle()
        rule.onRoot().captureToImage() // forces a draw pass: the card is recorded into the layer
        var image: ImageBitmap? = null
        rule.runOnUiThread { image = runBlocking { layer!!.toImageBitmap() } }
        val bitmap = image!!
        assertEquals(1080, bitmap.width)
        assertEquals(1920, bitmap.height)
        val file = File("build/share-card/13a_share-card-i-beat-kiki.png")
        ShareCardExport.writePng(bitmap, file)
        assertTrue(file.length() > 0)
        println("share card: ${file.absolutePath} ${bitmap.width}x${bitmap.height} ${file.length()} bytes")
    }

    @Test
    fun shareFile_perModeAndDay() {
        assertEquals("beat_kiki_endless_2026-11-29.png", ShareCardExport.fileName("endless", LocalDate.of(2026, 11, 29)))
    }
}
