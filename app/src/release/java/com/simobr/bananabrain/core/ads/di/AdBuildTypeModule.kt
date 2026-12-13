package com.simobr.bananabrain.core.ads.di

import android.content.Context
import com.google.android.ump.ConsentDebugSettings
import com.simobr.bananabrain.core.ads.AdLog
import com.simobr.bananabrain.core.ads.ConsentDebug
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Release: no "Ads" log and no UMP debug settings. */
@Module
@InstallIn(SingletonComponent::class)
object AdBuildTypeModule {
    @Provides
    fun adLog(): AdLog = AdLog { }

    @Provides
    fun consentDebug(): ConsentDebug = object : ConsentDebug {
        override fun settings(context: Context): ConsentDebugSettings? = null
        override fun testDeviceHash(): String? = null
    }
}
