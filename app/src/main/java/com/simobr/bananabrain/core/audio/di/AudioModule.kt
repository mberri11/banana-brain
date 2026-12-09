package com.simobr.bananabrain.core.audio.di

import com.simobr.bananabrain.core.audio.AppFeedback
import com.simobr.bananabrain.core.audio.Feedback
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface AudioModule {
    @Binds
    fun feedback(impl: AppFeedback): Feedback
}
