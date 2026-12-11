package com.simobr.bananabrain.core.share

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch

/**
 * The share pipeline of 13a / 13b, in one place: when the returned action runs, [card] is drawn
 * off-screen into a graphics layer ([OffscreenCapture], 3 px per dp), saved as a PNG in
 * cacheDir/share/[fileName] and handed with [message] to the Android Sharesheet (FileProvider,
 * no storage permission). Call it where the card may be composed (it takes no space).
 */
@Composable
fun rememberShareImage(fileName: String, message: String, card: @Composable () -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val layer = rememberGraphicsLayer()
    var capturing by remember { mutableStateOf(false) }
    val name by rememberUpdatedState(fileName)
    val text by rememberUpdatedState(message)
    if (capturing) OffscreenCapture(layer) { card() }
    LaunchedEffect(capturing) {
        if (!capturing) return@LaunchedEffect
        withFrameNanos { } // the card is recorded in this frame's draw pass
        withFrameNanos { }
        val image = layer.toImageBitmap()
        scope.launch {
            val uri = ShareCardExport.save(context, image, name)
            context.startActivity(ShareCardExport.chooser(uri, text))
        }
        capturing = false
    }
    return remember { { capturing = true } }
}
