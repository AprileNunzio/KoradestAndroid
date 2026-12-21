package com.nunziotech.koradest.core.ai.api

import com.nunziotech.koradest.core.model.Outcome
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable

/** Domains Kora can reason over; SCHOOL_LAWS is reserved for the future ternary legal knowledge base. */
@Serializable
enum class AiDomain {
    GENERAL,
    BUDGET,
    LEASE,
    NOIPA,
    ABSENCES,
    CAREER_SCORING,
    TAX_730,
    SCHOOL_LAWS,
}

@Serializable
enum class AiSupportStatus {
    AVAILABLE,
    DOWNLOADABLE,
    DOWNLOADING,
    UNAVAILABLE,
    DISABLED_BY_USER,
}

@Serializable
enum class KoraMood {
    IDLE,
    THINKING,
    SPEAKING,
    ACTION_READY,
    CLARIFYING,
    ERROR,
}

@Serializable
enum class AiRole {
    USER,
    ASSISTANT,
    SYSTEM,
}

@Serializable
enum class ActionRisk {
    LOW,
    MEDIUM,
    HIGH,
}

@Serializable
data class AiMessage(
    val id: String,
    val role: AiRole,
    val text: String,
    val timestampEpochMs: Long = 0L,
    val domain: AiDomain = AiDomain.GENERAL,
    val usedFallback: Boolean = false,
)

@Serializable
data class AiCapability(
    val status: AiSupportStatus,
    val engineName: String,
    val supportsStreaming: Boolean,
    val supportsSummarization: Boolean,
    val supportsStructuredJson: Boolean,
    val downloadProgress: Float? = null,
    val estimatedDownloadMb: Long? = null,
)

@Serializable
data class AiError(
    val code: String,
    val message: String,
    val recoverable: Boolean = true,
)

@Serializable
data class AiRequest(
    val systemInstruction: String,
    val messages: List<AiMessage>,
    val contextBlock: String = "",
    val maxOutputTokens: Int = 512,
    val temperature: Float = 0.2f,
)

sealed interface AiStreamEvent {
    data class Delta(val text: String) : AiStreamEvent
    data class Completed(val fullText: String, val latencyMs: Long) : AiStreamEvent
    data class Failed(val error: AiError) : AiStreamEvent
}

/** Read-only, verified facts produced by deterministic Kotlin calculators. */
data class AiContextSlice(
    val domain: AiDomain,
    val verifiedFacts: Map<String, String>,
    val conciseSummary: String,
)

/** Multi-turn clarifying prompt (used e.g. by the upcoming School Laws assistant). */
@Serializable
data class ClarificationQuestion(
    val id: String,
    val prompt: String,
    val options: List<String> = emptyList(),
    val domain: AiDomain = AiDomain.SCHOOL_LAWS,
)

@Serializable
data class PendingAction(
    val id: String,
    val toolId: String,
    val title: String,
    val previewSummary: String,
    val argumentsJson: String,
    val riskLevel: ActionRisk = ActionRisk.LOW,
)

sealed interface GuardResult {
    data object Passed : GuardResult
    data class Warning(val reason: String, val ungroundedNumbers: List<String> = emptyList()) : GuardResult
}

interface AiCapabilityProvider {
    val capability: StateFlow<AiCapability>
    suspend fun refresh(): AiCapability
    fun requestModelDownload(): Flow<AiCapability>
}

interface AiEngine {
    val id: String
    suspend fun generate(request: AiRequest): Outcome<String>
    fun stream(request: AiRequest): Flow<AiStreamEvent>
    suspend fun summarize(text: String, maxSentences: Int = 3): Outcome<String>
    suspend fun extractJson(prompt: String, schemaHint: String): Outcome<String>
    fun cancelActive()
}

interface AiContextProvider {
    val domain: AiDomain
    suspend fun build(query: String, today: LocalDate): AiContextSlice
}

interface AiTool {
    val id: String
    val description: String
    val domain: AiDomain
    suspend fun preview(argumentsJson: String): Outcome<PendingAction>
    suspend fun execute(action: PendingAction): Outcome<String>
}

interface AiToolRegistry {
    fun list(): List<AiTool>
    fun find(id: String): AiTool?
}

interface AiPromptGuard {
    fun sanitizeUserInput(raw: String): String
    fun stripSensitivePii(context: String): String
    fun verifyGroundedNumbers(output: String, allowedFacts: Map<String, String>): GuardResult
}

/** Ephemeral in-memory history cleared when Kora closes. */
interface AiMemoryStore {
    fun observe(sessionId: String): Flow<List<AiMessage>>
    suspend fun append(sessionId: String, message: AiMessage)
    suspend fun clearSession(sessionId: String)
    suspend fun clearAll()
}

sealed interface KoraEvent {
    data class StateChanged(val mood: KoraMood) : KoraEvent
    data class TextDelta(val chunk: String) : KoraEvent
    data class AnswerReady(
        val text: String,
        val usedFallback: Boolean,
        val sources: List<AiDomain>,
        val warning: String? = null,
    ) : KoraEvent
    data class ClarificationNeeded(val question: ClarificationQuestion) : KoraEvent
    data class ActionProposed(val action: PendingAction) : KoraEvent
    data class ActionCompleted(val message: String) : KoraEvent
    data class Failed(val error: AiError) : KoraEvent
}

interface KoraOrchestrator {
    val capability: StateFlow<AiCapability>
    fun observeHistory(sessionId: String): Flow<List<AiMessage>>
    fun ask(sessionId: String, userQuery: String, hintDomain: AiDomain? = null): Flow<KoraEvent>
    suspend fun confirmAction(action: PendingAction): Outcome<String>
    suspend fun cancelAction(actionId: String)
    suspend fun clearSession(sessionId: String)
    fun stop()
}
