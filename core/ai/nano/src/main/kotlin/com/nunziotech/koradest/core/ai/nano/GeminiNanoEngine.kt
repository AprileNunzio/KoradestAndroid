package com.nunziotech.koradest.core.ai.nano

import com.nunziotech.koradest.core.ai.api.AiCapabilityProvider
import com.nunziotech.koradest.core.ai.api.AiEngine
import com.nunziotech.koradest.core.ai.api.AiRequest
import com.nunziotech.koradest.core.ai.api.AiStreamEvent
import com.nunziotech.koradest.core.ai.api.AiSupportStatus
import com.nunziotech.koradest.core.ai.fallback.FallbackRuleEngine
import com.nunziotech.koradest.core.model.Outcome
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Real ML Kit GenAI Prompt API (Gemini Nano / AICore) engine adapter.
 * Automatically falls back to [FallbackRuleEngine] when Gemini Nano is not available
 * on the device or if an on-device inference error occurs.
 */
@Singleton
class GeminiNanoEngine @Inject constructor(
    private val capabilityProvider: AiCapabilityProvider,
    private val fallback: FallbackRuleEngine,
) : AiEngine {

    private val nanoProvider: GeminiNanoCapabilityProvider?
        get() = capabilityProvider as? GeminiNanoCapabilityProvider

    override val id: String
        get() = if (capabilityProvider.capability.value.status == AiSupportStatus.AVAILABLE) {
            ENGINE_ID
        } else {
            fallback.id
        }

    override suspend fun generate(request: AiRequest): Outcome<String> {
        val status = capabilityProvider.refresh().status
        val model = nanoProvider?.client
        if (status != AiSupportStatus.AVAILABLE || model == null) {
            return fallback.generate(request)
        }
        return try {
            val response = model.generateContent(buildPrompt(request))
            val text = response.candidates.firstOrNull()?.text?.trim().orEmpty()
            if (text.isNotEmpty()) Outcome.Success(text) else fallback.generate(request)
        } catch (_: Exception) {
            fallback.generate(request)
        }
    }

    override fun stream(request: AiRequest): Flow<AiStreamEvent> = flow {
        val startedAt = System.currentTimeMillis()
        when (val result = generate(request)) {
            is Outcome.Success -> {
                emit(AiStreamEvent.Delta(result.value))
                emit(AiStreamEvent.Completed(result.value, System.currentTimeMillis() - startedAt))
            }
            is Outcome.Failure -> {
                fallback.stream(request).collect { emit(it) }
            }
        }
    }

    override suspend fun summarize(text: String, maxSentences: Int): Outcome<String> {
        val status = capabilityProvider.capability.value.status
        val model = nanoProvider?.client
        if (status != AiSupportStatus.AVAILABLE || model == null) {
            return fallback.summarize(text, maxSentences)
        }
        return try {
            val prompt = "Riassumi in massimo $maxSentences frasi in italiano chiaro:\n\n$text"
            val response = model.generateContent(prompt)
            val summary = response.candidates.firstOrNull()?.text?.trim().orEmpty()
            if (summary.isNotEmpty()) Outcome.Success(summary) else fallback.summarize(text, maxSentences)
        } catch (_: Exception) {
            fallback.summarize(text, maxSentences)
        }
    }

    override suspend fun extractJson(prompt: String, schemaHint: String): Outcome<String> {
        val status = capabilityProvider.capability.value.status
        val model = nanoProvider?.client
        if (status != AiSupportStatus.AVAILABLE || model == null) {
            return fallback.extractJson(prompt, schemaHint)
        }
        return try {
            val fullPrompt = "Rispondi SOLO con JSON valido conforme a questo schema: $schemaHint\n\n$prompt"
            val response = model.generateContent(fullPrompt)
            val json = response.candidates.firstOrNull()?.text?.trim().orEmpty()
            if (json.isNotEmpty()) Outcome.Success(json) else fallback.extractJson(prompt, schemaHint)
        } catch (_: Exception) {
            fallback.extractJson(prompt, schemaHint)
        }
    }

    override fun cancelActive() {
        fallback.cancelActive()
    }

    private fun buildPrompt(request: AiRequest): String = buildString {
        appendLine(request.systemInstruction)
        if (request.contextBlock.isNotBlank()) {
            appendLine()
            appendLine("DATI VERIFICATI (usa solo questi numeri):")
            appendLine(request.contextBlock)
        }
        appendLine()
        appendLine("CONVERSAZIONE:")
        request.messages.takeLast(MAX_HISTORY_TURNS).forEach { msg ->
            appendLine("${msg.role.name}: ${msg.text}")
        }
        appendLine("ASSISTANT:")
    }

    companion object {
        const val ENGINE_ID = "gemini-nano-aicore"
        private const val MAX_HISTORY_TURNS = 8
    }
}
