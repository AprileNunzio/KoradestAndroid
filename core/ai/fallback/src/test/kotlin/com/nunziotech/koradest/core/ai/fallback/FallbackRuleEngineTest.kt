package com.nunziotech.koradest.core.ai.fallback

import com.nunziotech.koradest.core.ai.api.AiMessage
import com.nunziotech.koradest.core.ai.api.AiRequest
import com.nunziotech.koradest.core.ai.api.AiRole
import com.nunziotech.koradest.core.model.Outcome
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

class FallbackRuleEngineTest {

    private val engine = FallbackRuleEngine()

    @Test
    fun answersWithVerifiedContextWhenPresent() = runTest {
        val req = AiRequest(
            systemInstruction = "test",
            messages = listOf(AiMessage("1", AiRole.USER, "Come va il bilancio?")),
            contextBlock = "Disponibile mese: 1.200,00 €",
        )
        val result = engine.generate(req) as Outcome.Success
        assertTrue(result.value.contains("1.200,00 €"))
    }

    @Test
    fun summarizesToRequestedSentenceCount() = runTest {
        val result = engine.summarize("Prima frase. Seconda frase. Terza frase.", maxSentences = 2) as Outcome.Success
        assertTrue(result.value.contains("Prima frase."))
        assertTrue(result.value.contains("Seconda frase."))
        assertTrue(!result.value.contains("Terza frase."))
    }
}
