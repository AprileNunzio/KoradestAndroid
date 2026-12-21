package com.nunziotech.koradest.core.ai.fallback

import com.nunziotech.koradest.core.ai.api.AiEngine
import com.nunziotech.koradest.core.ai.api.AiRequest
import com.nunziotech.koradest.core.ai.api.AiStreamEvent
import com.nunziotech.koradest.core.model.Outcome
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Deterministic local fallback engine used when AICore / Gemini Nano is unavailable.
 * It echoes verified facts computed by Koradest's domain engines without inventing numbers.
 */
@Singleton
class FallbackRuleEngine @Inject constructor() : AiEngine {

    override val id: String = ENGINE_ID

    override suspend fun generate(request: AiRequest): Outcome<String> {
        val lastUser = request.messages.lastOrNull()?.text.orEmpty().trim()
        val context = request.contextBlock.trim()
        val answer = buildString {
            if (context.isNotEmpty()) {
                append(context)
            } else if (lastUser.contains("ciao", ignoreCase = true) || lastUser.contains("help", ignoreCase = true) || lastUser.contains("aiuto", ignoreCase = true)) {
                append("Ciao! Sono Kora. Posso aiutarti con Bilancio, Affitto, stipendi NoiPA, Assenze e Carriera. Chiedimi pure un riepilogo o un controllo sulle tue scadenze.")
            } else {
                append("Ho registrato la domanda: \"$lastUser\". Su questo dispositivo l'AI generativa locale (Gemini Nano) non è attiva, quindi ti rispondo con i dati certi dell'app: prova a chiedere di Bilancio, Affitto, NoiPA o Assenze.")
            }
        }
        return Outcome.Success(answer)
    }

    override fun stream(request: AiRequest): Flow<AiStreamEvent> = flow {
        val startedAt = System.currentTimeMillis()
        when (val result = generate(request)) {
            is Outcome.Success -> {
                emit(AiStreamEvent.Delta(result.value))
                emit(AiStreamEvent.Completed(result.value, System.currentTimeMillis() - startedAt))
            }
            is Outcome.Failure -> {
                emit(
                    AiStreamEvent.Failed(
                        com.nunziotech.koradest.core.ai.api.AiError(
                            code = "fallback_error",
                            message = result.error.toString(),
                        ),
                    ),
                )
            }
        }
    }

    override suspend fun summarize(text: String, maxSentences: Int): Outcome<String> {
        val sentences = text.split(Regex("(?<=[.!?])\\s+")).filter { it.isNotBlank() }
        return Outcome.Success(sentences.take(maxSentences.coerceAtLeast(1)).joinToString(" "))
    }

    override suspend fun extractJson(prompt: String, schemaHint: String): Outcome<String> =
        Outcome.Success("{}")

    override fun cancelActive() = Unit

    companion object {
        const val ENGINE_ID = "kora-rules-fallback"
    }
}
