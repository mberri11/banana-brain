package com.simobr.bananabrain.feature.daily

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
import com.simobr.bananabrain.core.designsystem.component.DailyShareCard
import com.simobr.bananabrain.core.designsystem.component.TileState
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.core.share.OffscreenCapture
import com.simobr.bananabrain.core.share.ShareCardExport
import com.simobr.bananabrain.feature.daily.ui.dailyShareCardText
import com.simobr.bananabrain.feature.daily.ui.shareMarks
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * 13b: the Daily card through the 13a export path (off-screen GraphicsLayer → ImageBitmap → PNG),
 * written to app/build/share-card/ to look at. Drawn at 3 px per dp: 1080 × 1920 px.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-mdpi", application = Application::class)
class DailyShareCardTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun card13b_renders1080x1920_png() {
        var layer: GraphicsLayer? = null
        val share = DailyFixtures.share()
        rule.setContent {
            BananaTheme(reduceMotion = true) {
                val l = rememberGraphicsLayer()
                layer = l
                val text = dailyShareCardText(share)
                Box(Modifier.fillMaxSize()) { OffscreenCapture(l) { DailyShareCard(text, shareMarks(share), share.outfit) } }
            }
        }
        rule.waitForIdle()
        rule.onRoot().captureToImage()
        var image: ImageBitmap? = null
        rule.runOnUiThread { image = runBlocking { layer!!.toImageBitmap() } }
        val bitmap = image!!
        assertEquals(1080, bitmap.width)
        assertEquals(1920, bitmap.height)
        val file = File("build/share-card/13b_share-card-daily-bunch.png")
        ShareCardExport.writePng(bitmap, file)
        assertTrue(file.length() > 0)
        println("share card: ${file.absolutePath} ${bitmap.width}x${bitmap.height} ${file.length()} bytes")
    }

    @Test
    fun marks_clearedPeeled_missedSplat_notReachedHidden() {
        val share = DailyFixtures.share()
        assertEquals(
            listOf(TileState.Peeled, TileState.Peeled, TileState.Peeled, TileState.Peeled, TileState.Wrong),
            shareMarks(share).map { it.state },
        )
        val left = share.copy(boards = share.boards.mapIndexed { i, b -> if (i >= 2) b.copy(played = false) else b })
        assertEquals(TileState.Hidden, shareMarks(left).last().state)
        assertEquals("daily_2026-11-29.png", ShareCardExport.dailyFileName("2026-11-29"))
    }
}
