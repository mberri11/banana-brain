package com.simobr.bananabrain.core.ads.di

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
    fun consentDebug(): ConsentDebug = ConsentDebug { null }
}
