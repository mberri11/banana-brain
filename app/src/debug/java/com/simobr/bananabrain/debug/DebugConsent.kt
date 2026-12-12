package com.simobr.bananabrain.debug

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import androidx.core.content.edit
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.UserMessagingPlatform
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.ads.AdLog
import com.simobr.bananabrain.core.ads.ConsentDebug
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Debug only. Route list rows "Consent: debug geography EEA" (off by default: normal runs never
 * get a debug geography) and "Reset consent" (ConsentInformation.reset()). The phone's UMP
 * test-device hash lives in src/debug/res/values/ads_debug.xml.
 */
@Singleton
class DebugConsent @Inject constructor(
    @ApplicationContext private val context: Context,
    private val log: AdLog,
) : ConsentDebug {
    private val prefs by lazy { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }

    var eea: Boolean
        get() = prefs.getBoolean(KEY_EEA, false)
        set(value) = prefs.edit { putBoolean(KEY_EEA, value) }

    override fun settings(context: Context): ConsentDebugSettings? {
        val hash = context.getString(R.string.ads_test_device_hash)
        log.d("debug geography EEA = $eea, test device hash set = ${hash.isNotEmpty()}, this device = ${deviceHash()}")
        if (!eea) return null
        return ConsentDebugSettings.Builder(context)
            .setDebugGeography(ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA)
            .apply { if (hash.isNotEmpty()) addTestDeviceHashedId(hash) }
            .build()
    }

    fun resetConsent() {
        UserMessagingPlatform.getConsentInformation(context).reset()
        log.d("consent reset")
    }

    /** What Google's SDKs call this device's hashed id: MD5 of ANDROID_ID, upper-case hex. */
    @SuppressLint("HardwareIds")
    private fun deviceHash(): String {
        val id = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: return "?"
        return MessageDigest.getInstance("MD5").digest(id.toByteArray()).joinToString("") { "%02X".format(it) }
    }

    private companion object {
        const val PREFS = "ads_debug"
        const val KEY_EEA = "debug_geography_eea"
    }
}
