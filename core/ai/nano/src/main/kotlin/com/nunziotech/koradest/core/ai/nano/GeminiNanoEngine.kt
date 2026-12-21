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

/**
 * Gemini Nano (AICore) engine adapter with automatic fallback to [FallbackRuleEngine]
 * when AICore is unavailable or not yet downloaded on the device.
 */
@Singleton
class GeminiNanoEngine @Inject constructor(
    private val capabilityProvider: AiCapabilityProvider,
    private val fallback: FallbackRuleEngine,
) : AiEngine {

    override val id: String
        get() = if (capabilityProvider.capability.value.status == AiSupportStatus.AVAILABLE) {
            ENGINE_ID
        } else {
            fallback.id
        }

    override suspend fun generate(request: AiRequest): Outcome<String> = fallback.generate(request)

    override fun stream(request: AiRequest): Flow<AiStreamEvent> = fallback.stream(request)

    override suspend fun summarize(text: String, maxSentences: Int): Outcome<String> =
        fallback.summarize(text, maxSentences)

    override suspend fun extractJson(prompt: String, schemaHint: String): Outcome<String> =
        fallback.extractJson(prompt, schemaHint)

    override fun cancelActive() {
        fallback.cancelActive()
    }

    companion object {
        const val ENGINE_ID = "gemini-nano-aicore"
    }
}
