package com.simobr.bananabrain.core.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

/**
 * 13a / 13b export (BB Screens C): "Rendered off-screen at 1080 × 1920 px (this frame × 3), PNG,
 * shared with Intent.ACTION_SEND + FileProvider." The file lives in cacheDir/share/; no storage
 * permission is involved.
 */
object ShareCardExport {
    /** The card is drawn at 3 px per dp, whatever the phone's density: 360 × 640 dp → 1080 × 1920 px. */
    const val SCALE = 3f
    const val DIR = "share"
    const val MIME = "image/png"
    private const val AUTHORITY_SUFFIX = ".share"
    private const val PNG_QUALITY = 100

    /** Writes [image] as a PNG to [file] (hardware bitmaps are copied to software first). */
    fun writePng(image: ImageBitmap, file: File) {
        val bitmap = image.asAndroidBitmap().let { b ->
            if (b.config == Bitmap.Config.HARDWARE) b.copy(Bitmap.Config.ARGB_8888, false) else b
        }
        file.parentFile?.mkdirs()
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
    }

    /** "beat_kiki_endless_2026-11-29.png": one file per mode and day, overwritten on a re-share. */
    fun fileName(modeKey: String, date: LocalDate): String = "beat_kiki_${modeKey}_$date.png"

    /** "daily_2026-11-29.png": the 13b card of the bunch of [dateIso], overwritten on a re-share. */
    fun dailyFileName(dateIso: String): String = "daily_$dateIso.png"

    /** Saves [image] to cacheDir/share/[name] and returns its FileProvider URI. */
    suspend fun save(context: Context, image: ImageBitmap, name: String): Uri = withContext(Dispatchers.IO) {
        val file = File(File(context.cacheDir, DIR), name)
        writePng(image, file)
        FileProvider.getUriForFile(context, context.packageName + AUTHORITY_SUFFIX, file)
    }

    /** The Android Sharesheet for the card PNG and the share text ("I beat Kiki: 10 vs 9 in Banana Brain."). */
    fun chooser(uri: Uri, text: String): Intent {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = MIME
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, text)
            clipData = ClipData.newRawUri(null, uri) // the Sharesheet's image preview
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(send, null)
    }
}

/**
 * Draws [content] into [layer] without showing it: at [ShareCardExport.SCALE] px per dp and font
 * scale 1, so the image is the same on every phone. It takes no space; nothing reaches the
 * screen because the layer is recorded, never drawn. Read it with `layer.toImageBitmap()` once a
 * frame has been drawn.
 */
@Composable
fun OffscreenCapture(layer: GraphicsLayer, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalDensity provides Density(ShareCardExport.SCALE, fontScale = 1f)) {
        Box(
            Modifier.layout { measurable, _ ->
                val placeable = measurable.measure(Constraints())
                layout(0, 0) { placeable.place(0, 0) }
            },
        ) {
            Box(Modifier.drawWithContent { layer.record { this@drawWithContent.drawContent() } }) {
                content()
            }
        }
    }
}
