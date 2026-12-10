package com.simobr.bananabrain.core.ads.di

import com.simobr.bananabrain.core.ads.AdGate
import com.simobr.bananabrain.core.ads.StubAdGate
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** P12 swaps [StubAdGate] for the AdMob gate. */
@Module
@InstallIn(SingletonComponent::class)
abstract class AdsModule {
    @Binds
    abstract fun adGate(stub: StubAdGate): AdGate
}
