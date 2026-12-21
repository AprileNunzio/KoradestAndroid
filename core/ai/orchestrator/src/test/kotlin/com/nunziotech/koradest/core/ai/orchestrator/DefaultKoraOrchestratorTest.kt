package com.nunziotech.koradest.core.ai.orchestrator

import com.nunziotech.koradest.core.ai.api.AiCapability
import com.nunziotech.koradest.core.ai.api.AiCapabilityProvider
import com.nunziotech.koradest.core.ai.api.AiContextProvider
import com.nunziotech.koradest.core.ai.api.AiContextSlice
import com.nunziotech.koradest.core.ai.api.AiDomain
import com.nunziotech.koradest.core.ai.api.AiEngine
import com.nunziotech.koradest.core.ai.api.AiRequest
import com.nunziotech.koradest.core.ai.api.AiStreamEvent
import com.nunziotech.koradest.core.ai.api.AiSupportStatus
import com.nunziotech.koradest.core.ai.api.GuardResult
import com.nunziotech.koradest.core.ai.api.KoraEvent
import com.nunziotech.koradest.core.model.Outcome
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultKoraOrchestratorTest {

    private val clock = Clock.fixed(Instant.parse("2026-12-21T10:00:00Z"), ZoneOffset.UTC)

    private val fakeCapability = object : AiCapabilityProvider {
        override val capability: StateFlow<AiCapability> = MutableStateFlow(
            AiCapability(AiSupportStatus.UNAVAILABLE, "Fake", true, true, false),
        )
        override suspend fun refresh(): AiCapability = capability.value
        override fun requestModelDownload(): Flow<AiCapability> = flow { emit(capability.value) }
    }

    private val fakeEngine = object : AiEngine {
        override val id = "fake"
        override suspend fun generate(request: AiRequest) = Outcome.Success(request.contextBlock)
        override fun stream(request: AiRequest): Flow<AiStreamEvent> = flow {
            emit(AiStreamEvent.Delta(request.contextBlock))
            emit(AiStreamEvent.Completed(request.contextBlock, 5L))
        }
        override suspend fun summarize(text: String, maxSentences: Int) = Outcome.Success(text)
        override suspend fun extractJson(prompt: String, schemaHint: String) = Outcome.Success("{}")
        override fun cancelActive() = Unit
    }

    @Test
    fun stripsPiiAndFlagsUngroundedNumbers() {
        val guard = DefaultAiPromptGuard()
        val cleaned = guard.stripSensitivePii("CF RSSMRA80A01H501U IBAN IT60X0542811101000000123456")
        assertTrue(!cleaned.contains("RSSMRA80A01H501U"))
        assertTrue(!cleaned.contains("IT60X0542811101000000123456"))

        val warn = guard.verifyGroundedNumbers("Devi pagare 999,00 €", mapOf("rent" to "500,00 €"))
        assertTrue(warn is GuardResult.Warning)
        val ok = guard.verifyGroundedNumbers("Canone: 500,00 €", mapOf("rent" to "500,00 €"))
        assertEquals(GuardResult.Passed, ok)
    }

    @Test
    fun routesSchoolLawsToClarifyingQuestionWhenProviderAbsent() = runTest {
        val memory = InMemoryAiMemoryStore()
        val orch = DefaultKoraOrchestrator(
            fakeCapability, fakeEngine, memory, DefaultAiPromptGuard(), DefaultAiToolRegistry(emptySet()),
            emptySet(), clock,
        )
        val events = orch.ask("s1", "Che legge vale per la malattia?").toList()
        assertTrue(events.any { it is KoraEvent.ClarificationNeeded })
        orch.clearSession("s1")
        assertTrue(memory.observe("s1").first().isEmpty())
    }

    @Test
    fun injectsVerifiedLeaseFactsAndClearsEphemeralHistory() = runTest {
        val memory = InMemoryAiMemoryStore()
        val leaseProvider = object : AiContextProvider {
            override val domain = AiDomain.LEASE
            override suspend fun build(query: String, today: LocalDate) = AiContextSlice(
                domain = AiDomain.LEASE,
                verifiedFacts = mapOf("rent" to "500,00 €"),
                conciseSummary = "Affitto mensile: 500,00 €",
            )
        }
        val orch = DefaultKoraOrchestrator(
            fakeCapability, fakeEngine, memory, DefaultAiPromptGuard(), DefaultAiToolRegistry(emptySet()),
            setOf(leaseProvider), clock,
        )
        val events = orch.ask("s2", "Quanto pago di affitto?").toList()
        val ready = events.filterIsInstance<KoraEvent.AnswerReady>().single()
        assertTrue(ready.text.contains("500,00 €"))
        assertEquals(listOf(AiDomain.LEASE), ready.sources)
        assertEquals(2, memory.observe("s2").first().size)
        orch.clearSession("s2")
        assertTrue(memory.observe("s2").first().isEmpty())
    }
}
