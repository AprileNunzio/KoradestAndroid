package com.nunziotech.koradest.core.ai.nano

import com.nunziotech.koradest.core.ai.api.AiCapabilityProvider
import com.nunziotech.koradest.core.ai.api.AiEngine
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class GeminiNanoModule {

    @Binds
    @Singleton
    abstract fun bindCapabilityProvider(impl: GeminiNanoCapabilityProvider): AiCapabilityProvider

    @Binds
    @Singleton
    abstract fun bindEngine(impl: GeminiNanoEngine): AiEngine
}
