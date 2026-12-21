package com.nunziotech.koradest.core.ai.orchestrator

import com.nunziotech.koradest.core.ai.api.AiContextProvider
import com.nunziotech.koradest.core.ai.api.AiMemoryStore
import com.nunziotech.koradest.core.ai.api.AiPromptGuard
import com.nunziotech.koradest.core.ai.api.AiTool
import com.nunziotech.koradest.core.ai.api.AiToolRegistry
import com.nunziotech.koradest.core.ai.api.KoraOrchestrator
import com.nunziotech.koradest.core.ai.orchestrator.providers.BudgetAiContextProvider
import com.nunziotech.koradest.core.ai.orchestrator.providers.LeaseAiContextProvider
import com.nunziotech.koradest.core.ai.orchestrator.providers.NoipaAiContextProvider
import com.nunziotech.koradest.core.ai.orchestrator.tools.AddExpenseAiTool
import com.nunziotech.koradest.core.ai.orchestrator.tools.PostponeLeaseAiTool
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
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

    @Binds
    @IntoSet
    abstract fun bindBudgetProvider(impl: BudgetAiContextProvider): AiContextProvider

    @Binds
    @IntoSet
    abstract fun bindLeaseProvider(impl: LeaseAiContextProvider): AiContextProvider

    @Binds
    @IntoSet
    abstract fun bindNoipaProvider(impl: NoipaAiContextProvider): AiContextProvider

    @Binds
    @IntoSet
    abstract fun bindAddExpenseTool(impl: AddExpenseAiTool): AiTool

    @Binds
    @IntoSet
    abstract fun bindPostponeLeaseTool(impl: PostponeLeaseAiTool): AiTool
}
