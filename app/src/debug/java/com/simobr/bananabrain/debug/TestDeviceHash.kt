package com.simobr.bananabrain.debug

import java.security.MessageDigest

/** What Google's ad SDKs call a device's hashed id: MD5 of Settings.Secure.ANDROID_ID, upper-case hex. */
object TestDeviceHash {
    fun of(androidId: String): String =
        MessageDigest.getInstance("MD5").digest(androidId.toByteArray()).joinToString("") { "%02X".format(it) }
}
