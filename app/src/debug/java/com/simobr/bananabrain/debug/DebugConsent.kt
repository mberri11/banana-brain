package com.simobr.bananabrain.debug

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import androidx.core.content.edit
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.UserMessagingPlatform
import com.simobr.bananabrain.core.ads.AdLog
import com.simobr.bananabrain.core.ads.ConsentDebug
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Debug only. Route list rows "Consent: debug geography EEA" (off by default: normal runs never
 * get a debug geography) and "Reset consent" (ConsentInformation.reset()). The phone's UMP
 * test-device hash is computed at run time ([TestDeviceHash]).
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
        val hash = testDeviceHash()
        log.d("debug geography EEA = $eea, test device hash = $hash")
        if (!eea) return null
        return ConsentDebugSettings.Builder(context)
            .setDebugGeography(ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA)
            .apply { if (hash != null) addTestDeviceHashedId(hash) }
            .build()
    }

    fun resetConsent() {
        UserMessagingPlatform.getConsentInformation(context).reset()
        log.d("consent reset")
    }

    /** This phone's hashed id (MD5 of ANDROID_ID, upper-case hex); null if the id cannot be read. */
    @SuppressLint("HardwareIds")
    override fun testDeviceHash(): String? =
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)?.let(TestDeviceHash::of)

    private companion object {
        const val PREFS = "ads_debug"
        const val KEY_EEA = "debug_geography_eea"
    }
}
