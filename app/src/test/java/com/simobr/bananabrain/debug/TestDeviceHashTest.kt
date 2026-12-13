package com.simobr.bananabrain.debug

import org.junit.Assert.assertEquals
import org.junit.Test

/** The UMP / AdMob test-device hash: MD5 of ANDROID_ID, upper-case hex (debug code). */
class TestDeviceHashTest {
    @Test
    fun md5UpperHex_ofAFixedId() {
        assertEquals("900150983CD24FB0D6963F7D28E17F72", TestDeviceHash.of("abc"))
        assertEquals("D41D8CD98F00B204E9800998ECF8427E", TestDeviceHash.of(""))
    }
}
