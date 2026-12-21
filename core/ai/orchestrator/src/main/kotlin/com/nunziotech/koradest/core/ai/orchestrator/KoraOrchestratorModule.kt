package com.nunziotech.koradest.core.ai.orchestrator

import com.nunziotech.koradest.core.ai.api.AiContextProvider
import com.nunziotech.koradest.core.ai.api.AiMemoryStore
import com.nunziotech.koradest.core.ai.api.AiPromptGuard
import com.nunziotech.koradest.core.ai.api.AiTool
import com.nunziotech.koradest.core.ai.api.AiToolRegistry
import com.nunziotech.koradest.core.ai.api.KoraOrchestrator
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class KoraOrchestratorModule {

    @Binds
    @Singleton
    abstract fun bindMemoryStore(impl: InMemoryAiMemoryStore): AiMemoryStore

    @Binds
    @Singleton
    abstract fun bindPromptGuard(impl: DefaultAiPromptGuard): AiPromptGuard

    @Binds
    @Singleton
    abstract fun bindToolRegistry(impl: DefaultAiToolRegistry): AiToolRegistry

    @Binds
    @Singleton
    abstract fun bindOrchestrator(impl: DefaultKoraOrchestrator): KoraOrchestrator

    @Multibinds
    abstract fun contextProviders(): Set<@JvmSuppressWildcards AiContextProvider>

    @Multibinds
    abstract fun tools(): Set<@JvmSuppressWildcards AiTool>
}
