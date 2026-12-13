package com.simobr.bananabrain.core.ads.di

import com.simobr.bananabrain.core.ads.AdSdk
import com.simobr.bananabrain.core.ads.admob.AdMobSdk
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Google's UMP + Mobile Ads. AdLog and ConsentDebug are bound per build type (src/debug, src/release). */
@Module
@InstallIn(SingletonComponent::class)
abstract class AdsModule {
    @Binds
    abstract fun adSdk(admob: AdMobSdk): AdSdk
}
