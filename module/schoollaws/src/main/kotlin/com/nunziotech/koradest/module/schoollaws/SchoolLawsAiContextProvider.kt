package com.nunziotech.koradest.module.schoollaws

import com.nunziotech.koradest.core.ai.api.AiContextProvider
import com.nunziotech.koradest.core.ai.api.AiContextSlice
import com.nunziotech.koradest.core.ai.api.AiDomain
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Plugs the independent School Laws catalog into Kora via a zero-token local BM25 search engine.
 * Only the top 2–3 relevant law chunks (with exact formulas & contract rules) enter the prompt.
 */
@Singleton
class SchoolLawsAiContextProvider @Inject constructor() : AiContextProvider {

    override val domain: AiDomain = AiDomain.SCHOOL_LAWS

    private val engine: SchoolLawSearchEngine by lazy {
        val classified = SchoolLawScanner.loadBuiltInCatalog().map(SchoolLawScanner::classify)
        SchoolLawSearchEngine(classified)
    }

    override suspend fun build(query: String, today: LocalDate): AiContextSlice {
        val result = engine.search(query = query, topK = 3)
        if (result.matches.isEmpty()) {
            return AiContextSlice(
                domain = domain,
                verifiedFacts = emptyMap(),
                conciseSummary = "Non ho trovato una norma specifica nell'archivio locale per questa domanda. Prova con parole chiave come malattia, ferie, 104, permessi, supplenze, ATA o maternità.",
            )
        }
        val facts = result.matches.associate { match ->
            match.law.document.id to "${match.law.document.source} (${match.law.document.article})"
        }
        val summary = buildString {
            result.clarifyingQuestion?.let { q ->
                appendLine("Nota: $q")
                appendLine()
            }
            result.matches.forEach { match ->
                val d = match.law.document
                appendLine("${d.title} — ${d.source} (${d.article})")
                appendLine("Percorso: ${match.law.path.macro.label} > ${match.law.path.category.label} > ${match.law.path.topic}")
                appendLine(d.summary)
                if (d.formula.isNotBlank()) appendLine("Formula: ${d.formula}")
                if (d.rulesByRole.isNotEmpty()) {
                    appendLine("Regole per profilo:")
                    d.rulesByRole.forEach { (role, rule) -> appendLine("- $role: $rule") }
                }
                if (d.practicalAdvice.isNotEmpty()) {
                    appendLine("Consigli pratici:")
                    d.practicalAdvice.forEach { appendLine("- $it") }
                }
                if (d.procedureSteps.isNotEmpty()) {
                    appendLine("Procedura:")
                    d.procedureSteps.forEach { appendLine("  $it") }
                }
                if (d.sanctionsOrDeadlines.isNotBlank()) appendLine("Termini/sanzioni: ${d.sanctionsOrDeadlines}")
                match.matchedQa?.let { qa ->
                    appendLine("Q: ${qa.question}")
                    appendLine("A: ${qa.answer}")
                }
                appendLine()
            }
        }.trim()
        return AiContextSlice(domain = domain, verifiedFacts = facts, conciseSummary = summary)
    }
}
