package com.simobr.bananabrain.core.ads

import android.content.Context
import com.google.android.ump.ConsentDebugSettings

/**
 * UMP debug settings. Debug builds: the EEA debug geography and this phone's test-device hash,
 * only while switched on in the debug route list. Release builds: none, ever.
 */
fun interface ConsentDebug {
    fun settings(context: Context): ConsentDebugSettings?
}
