package com.simobr.bananabrain.core.ads

import android.content.Context
import com.google.android.ump.ConsentDebugSettings

/**
 * UMP debug settings. Debug builds: the EEA debug geography and this phone's test-device hash
 * (computed at run time), only while switched on in the debug route list. Release builds: none, ever.
 */
interface ConsentDebug {
    fun settings(context: Context): ConsentDebugSettings?

    /** This phone's UMP / AdMob test-device hash for the "Ads" start line; null in release. */
    fun testDeviceHash(): String?
}
