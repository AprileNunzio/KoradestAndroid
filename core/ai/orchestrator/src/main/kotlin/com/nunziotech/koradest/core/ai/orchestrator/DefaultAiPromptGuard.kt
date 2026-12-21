package com.nunziotech.koradest.core.ai.orchestrator

import com.nunziotech.koradest.core.ai.api.AiPromptGuard
import com.nunziotech.koradest.core.ai.api.GuardResult
import javax.inject.Inject
import javax.inject.Singleton

/** Sanitizes user input, strips PII before LLM calls, and checks that numbers stay grounded. */
@Singleton
class DefaultAiPromptGuard @Inject constructor() : AiPromptGuard {

    override fun sanitizeUserInput(raw: String): String =
        raw.replace(ControlChars, " ").trim().take(MAX_INPUT_LENGTH)

    override fun stripSensitivePii(context: String): String =
        context
            .replace(ItalianTaxCode, "[CF]")
            .replace(IbanPattern, "[IBAN]")

    override fun verifyGroundedNumbers(output: String, allowedFacts: Map<String, String>): GuardResult {
        if (allowedFacts.isEmpty()) return GuardResult.Passed
        val allowedBlob = allowedFacts.values.joinToString(" ")
        val currencyNumbers = CurrencyPattern.findAll(output).map { it.value.trim() }.toList()
        val ungrounded = currencyNumbers.filterNot { allowedBlob.contains(it) }.distinct()
        return if (ungrounded.isEmpty()) {
            GuardResult.Passed
        } else {
            GuardResult.Warning(
                reason = "Alcuni importi potrebbero non provenire dai calcoli verificati.",
                ungroundedNumbers = ungrounded,
            )
        }
    }

    companion object {
        private const val MAX_INPUT_LENGTH = 800
        private val ControlChars = Regex("[\\p{Cntrl}&&[^\n\t]]")
        private val ItalianTaxCode = Regex("\\b[A-Z]{6}\\d{2}[A-Z]\\d{2}[A-Z]\\d{3}[A-Z]\\b")
        private val IbanPattern = Regex("\\bIT\\d{2}[A-Z]\\d{10}[0-9A-Z]{12}\\b", RegexOption.IGNORE_CASE)
        private val CurrencyPattern = Regex("\\d{1,3}(?:\\.\\d{3})*(?:,\\d{2})?\\s?€")
    }
}
