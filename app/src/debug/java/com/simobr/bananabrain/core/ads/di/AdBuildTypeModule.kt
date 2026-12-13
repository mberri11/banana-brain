package com.simobr.bananabrain.core.ads.di

import android.util.Log
import com.simobr.bananabrain.core.ads.AdLog
import com.simobr.bananabrain.core.ads.ConsentDebug
import com.simobr.bananabrain.debug.DebugConsent
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Debug: the "Ads" log tag (Log.i: some phones drop Log.d), and UMP debug settings switched from the route list. */
@Module
@InstallIn(SingletonComponent::class)
object AdBuildTypeModule {
    private const val TAG = "Ads"

    @Provides
    fun adLog(): AdLog = AdLog { Log.i(TAG, it) }

    @Provides
    fun consentDebug(debug: DebugConsent): ConsentDebug = debug
}
