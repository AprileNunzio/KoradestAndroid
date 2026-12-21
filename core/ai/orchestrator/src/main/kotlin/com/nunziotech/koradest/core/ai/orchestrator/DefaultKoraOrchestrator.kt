package com.nunziotech.koradest.core.ai.orchestrator

import com.nunziotech.koradest.core.ai.api.AiCapability
import com.nunziotech.koradest.core.ai.api.AiCapabilityProvider
import com.nunziotech.koradest.core.ai.api.AiContextProvider
import com.nunziotech.koradest.core.ai.api.AiDomain
import com.nunziotech.koradest.core.ai.api.AiEngine
import com.nunziotech.koradest.core.ai.api.AiError
import com.nunziotech.koradest.core.ai.api.AiMemoryStore
import com.nunziotech.koradest.core.ai.api.AiMessage
import com.nunziotech.koradest.core.ai.api.AiPromptGuard
import com.nunziotech.koradest.core.ai.api.AiRequest
import com.nunziotech.koradest.core.ai.api.AiRole
import com.nunziotech.koradest.core.ai.api.AiStreamEvent
import com.nunziotech.koradest.core.ai.api.AiSupportStatus
import com.nunziotech.koradest.core.ai.api.AiToolRegistry
import com.nunziotech.koradest.core.ai.api.ClarificationQuestion
import com.nunziotech.koradest.core.ai.api.GuardResult
import com.nunziotech.koradest.core.ai.api.KoraEvent
import com.nunziotech.koradest.core.ai.api.KoraMood
import com.nunziotech.koradest.core.ai.api.KoraOrchestrator
import com.nunziotech.koradest.core.ai.api.PendingAction
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import java.time.Clock
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow

@Singleton
class DefaultKoraOrchestrator @Inject constructor(
    private val capabilityProvider: AiCapabilityProvider,
    private val engine: AiEngine,
    private val memory: AiMemoryStore,
    private val guard: AiPromptGuard,
    private val toolRegistry: AiToolRegistry,
    private val contextProviders: Set<@JvmSuppressWildcards AiContextProvider>,
    private val clock: Clock,
) : KoraOrchestrator {

    override val capability: StateFlow<AiCapability> = capabilityProvider.capability

    private val pendingActions = mutableMapOf<String, PendingAction>()

    override fun observeHistory(sessionId: String): Flow<List<AiMessage>> = memory.observe(sessionId)

    override fun ask(
        sessionId: String,
        userQuery: String,
        hintDomain: AiDomain?,
    ): Flow<KoraEvent> = flow {
        val sanitized = guard.sanitizeUserInput(userQuery)
        if (sanitized.isBlank()) {
            emit(KoraEvent.Failed(AiError("empty_query", "Scrivi una domanda per Kora.")))
            return@flow
        }

        val domains = KoraIntentRouter.detectDomains(sanitized, hintDomain)
        val primaryDomain = domains.first()
        val now = clock.millis()
        val userMsg = AiMessage(
            id = UUID.randomUUID().toString(),
            role = AiRole.USER,
            text = sanitized,
            timestampEpochMs = now,
            domain = primaryDomain,
        )
        memory.append(sessionId, userMsg)
        emit(KoraEvent.StateChanged(KoraMood.THINKING))

        // Multi-turn clarification hook for the upcoming School Laws knowledge base.
        val hasSchoolLawsProvider = contextProviders.any { it.domain == AiDomain.SCHOOL_LAWS }
        if (AiDomain.SCHOOL_LAWS in domains && !hasSchoolLawsProvider) {
            val question = ClarificationQuestion(
                id = UUID.randomUUID().toString(),
                prompt = "Per darti una risposta precisa sulle norme scolastiche mi servirà sapere il tuo profilo e contratto. Che tipo di contratto hai?",
                options = listOf("Tempo indeterminato", "Tempo determinato (30/06)", "Tempo determinato (31/08)", "Supplenza breve"),
                domain = AiDomain.SCHOOL_LAWS,
            )
            memory.append(
                sessionId,
                AiMessage(
                    id = UUID.randomUUID().toString(),
                    role = AiRole.ASSISTANT,
                    text = question.prompt,
                    timestampEpochMs = clock.millis(),
                    domain = AiDomain.SCHOOL_LAWS,
                    usedFallback = true,
                ),
            )
            emit(KoraEvent.StateChanged(KoraMood.CLARIFYING))
            emit(KoraEvent.ClarificationNeeded(question))
            return@flow
        }

        val today = LocalDate.now(clock)
        val slices = contextProviders
            .filter { it.domain in domains }
            .map { it.build(sanitized, today) }
        val verifiedFacts = buildMap {
            slices.forEach { putAll(it.verifiedFacts) }
        }
        val rawContext = slices.joinToString("\n\n") { it.conciseSummary }
        val safeContext = guard.stripSensitivePii(rawContext)
        val history = memory.observe(sessionId).first()

        val request = AiRequest(
            systemInstruction = SYSTEM_INSTRUCTION,
            messages = history,
            contextBlock = safeContext,
        )
        val usedFallback = capability.value.status != AiSupportStatus.AVAILABLE
        val buffer = StringBuilder()

        emit(KoraEvent.StateChanged(KoraMood.SPEAKING))
        engine.stream(request).collect { event ->
            when (event) {
                is AiStreamEvent.Delta -> {
                    buffer.append(event.text)
                    emit(KoraEvent.TextDelta(event.text))
                }
                is AiStreamEvent.Completed -> {
                    val finalText = event.fullText.ifBlank { buffer.toString() }
                    val warning = when (val check = guard.verifyGroundedNumbers(finalText, verifiedFacts)) {
                        GuardResult.Passed -> null
                        is GuardResult.Warning -> check.reason
                    }
                    memory.append(
                        sessionId,
                        AiMessage(
                            id = UUID.randomUUID().toString(),
                            role = AiRole.ASSISTANT,
                            text = finalText,
                            timestampEpochMs = clock.millis(),
                            domain = primaryDomain,
                            usedFallback = usedFallback,
                        ),
                    )
                    emit(KoraEvent.AnswerReady(finalText, usedFallback, domains, warning))
                    emit(KoraEvent.StateChanged(KoraMood.IDLE))
                }
                is AiStreamEvent.Failed -> {
                    emit(KoraEvent.StateChanged(KoraMood.ERROR))
                    emit(KoraEvent.Failed(event.error))
                }
            }
        }
    }

    override suspend fun confirmAction(action: PendingAction): Outcome<String> {
        val tool = toolRegistry.find(action.toolId)
            ?: return Outcome.Failure(AppError.Validation("tool.missing"))
        pendingActions.remove(action.id)
        return tool.execute(action)
    }

    override suspend fun cancelAction(actionId: String) {
        pendingActions.remove(actionId)
    }

    override suspend fun clearSession(sessionId: String) {
        memory.clearSession(sessionId)
    }

    override fun stop() {
        engine.cancelActive()
    }

    companion object {
        private const val SYSTEM_INSTRUCTION =
            "Sei Kora, la mascotte assistente locale di Koradest. Rispondi in italiano chiaro e conciso, " +
                "basandoti esclusivamente sui dati verificati forniti nel contesto. Non inventare mai importi o date."
    }
}
