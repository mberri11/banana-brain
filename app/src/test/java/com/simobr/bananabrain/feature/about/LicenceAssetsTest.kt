package com.simobr.bananabrain.feature.about

import com.simobr.bananabrain.feature.about.state.AboutViewModel
import org.junit.Assert.assertArrayEquals
import org.junit.Test
import java.io.File

/** The licences 21 shows are the design's font licences, byte for byte (OFL for Fredoka, Apache 2.0 for Luckiest Guy). */
class LicenceAssetsTest {

    @Test
    fun assetsAreTheDesignFiles() {
        mapOf(
            AboutViewModel.FREDOKA_ASSET to "Fredoka_LICENSE.txt",
            AboutViewModel.LUCKIEST_GUY_ASSET to "LuckiestGuy_LICENSE.txt",
        ).forEach { (asset, design) ->
            assertArrayEquals(asset, File("../design/fonts_licences/$design").readBytes(), File("src/main/assets/$asset").readBytes())
        }
    }
}
