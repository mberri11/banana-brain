package com.simobr.bananabrain.core.audio

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** The sting lengths in [Stings] are the lengths of the OGG files (last granule / sample rate). */
class SoundLengthTest {

    private fun lengthMs(name: String): Long {
        val bytes = File("src/main/res/raw/$name.ogg").readBytes()
        val id = bytes.indexOf("\u0001vorbis")
        val rate = ByteBuffer.wrap(bytes, id + RATE_OFFSET, Int.SIZE_BYTES).order(ByteOrder.LITTLE_ENDIAN).int
        val lastPage = bytes.lastIndexOf("OggS")
        val granule = ByteBuffer.wrap(bytes, lastPage + GRANULE_OFFSET, Long.SIZE_BYTES).order(ByteOrder.LITTLE_ENDIAN).long
        return Math.round(granule * MS_PER_S / rate)
    }

    @Test
    fun stingLengths_areTheFileLengths() {
        for (sfx in listOf(Sfx.GAME_OVER, Sfx.NEW_BEST, Sfx.STING_FANFARE, Sfx.BANANA_THUD)) {
            assertEquals(sfx.fileName, lengthMs(sfx.fileName), Stings.lengthMs(sfx))
        }
    }

    private fun ByteArray.indexOf(text: String): Int {
        val needle = text.toByteArray(Charsets.ISO_8859_1)
        return (0..size - needle.size).first { i -> needle.indices.all { this[i + it] == needle[it] } }
    }

    private fun ByteArray.lastIndexOf(text: String): Int {
        val needle = text.toByteArray(Charsets.ISO_8859_1)
        return (size - needle.size downTo 0).first { i -> needle.indices.all { this[i + it] == needle[it] } }
    }

    private companion object {
        const val RATE_OFFSET = 12
        const val GRANULE_OFFSET = 6
        const val MS_PER_S = 1_000.0
    }
}
