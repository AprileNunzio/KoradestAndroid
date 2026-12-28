package com.nunziotech.koradest.module.schoollaws

import kotlin.math.ln

/**
 * Zero-token local BM25 retrieval engine + profile/contract filter + ambiguity detector.
 * Designed so Gemini Nano only ever receives the top 2–3 relevant law chunks (~300–600 tokens).
 */
class SchoolLawSearchEngine(
    private val catalog: List<ClassifiedLaw>,
) {
    private val stopWords = setOf(
        "il", "lo", "la", "i", "gli", "le", "un", "uno", "una", "di", "del", "dello", "della",
        "dei", "degli", "delle", "a", "al", "allo", "alla", "da", "dal", "dalla", "in", "nel",
        "nella", "con", "su", "sul", "sulla", "per", "tra", "fra", "che", "chi", "cui", "come",
        "dove", "quando", "quanto", "quanti", "quante", "sono", "sei", "era", "fare", "posso",
        "devo", "vale", "legge", "leggi", "non", "piu", "più", "anche", "solo", "mio", "mia",
    )

    private val indexedDocs: List<IndexedDoc> = catalog.map { law ->
        val doc = law.document
        val titleTokens = tokenize(doc.title)
        val kwTokens = tokenize(doc.keywords.joinToString(" "))
        val qaTokens = tokenize(doc.qa.joinToString(" ") { "${it.question} ${it.answer}" })
        val bodyTokens = tokenize(
            listOf(
                doc.source,
                doc.article,
                doc.summary,
                doc.formula,
                doc.rulesByContract.values.joinToString(" "),
                doc.rulesByRole.values.joinToString(" "),
            ).joinToString(" "),
        )
        val termFreqs = mutableMapOf<String, Double>()
        titleTokens.forEach { termFreqs[it] = (termFreqs[it] ?: 0.0) + 3.0 }
        kwTokens.forEach { termFreqs[it] = (termFreqs[it] ?: 0.0) + 2.5 }
        qaTokens.forEach { termFreqs[it] = (termFreqs[it] ?: 0.0) + 1.8 }
        bodyTokens.forEach { termFreqs[it] = (termFreqs[it] ?: 0.0) + 1.0 }
        val docLen = termFreqs.values.sum().coerceAtLeast(1.0)
        IndexedDoc(law, termFreqs, docLen)
    }

    private val avgDocLen: Double =
        if (indexedDocs.isEmpty()) 1.0 else indexedDocs.sumOf { it.length } / indexedDocs.size

    private val idfCache: Map<String, Double> = run {
        val n = indexedDocs.size.toDouble()
        val df = mutableMapOf<String, Int>()
        indexedDocs.forEach { doc ->
            doc.termFreqs.keys.forEach { term -> df[term] = (df[term] ?: 0) + 1 }
        }
        df.mapValues { (_, count) -> ln(1.0 + (n - count + 0.5) / (count + 0.5)) }
    }

    fun search(
        query: String,
        role: String? = null,
        contractType: String? = null,
        topK: Int = DEFAULT_TOP_K,
        subRole: String? = null,
    ): SchoolLawSearchResult {
        val qTokens = tokenize(query)
        val normalizedRole = role?.uppercase()?.takeIf { it.isNotBlank() }
        val normalizedSubRole = subRole?.uppercase()?.takeIf { it.isNotBlank() }
        val normalizedContract = contractType?.uppercase()?.takeIf { it.isNotBlank() }

        val candidates = indexedDocs.filter { indexed ->
            val doc = indexed.law.document
            doc.effective &&
                (normalizedRole == null || doc.appliesTo.any { it.equals(normalizedRole, ignoreCase = true) }) &&
                (normalizedContract == null || doc.contractTypes.any { it.equals(normalizedContract, ignoreCase = true) })
        }

        val ranked = candidates.mapNotNull { indexed ->
            val baseScore = bm25Score(qTokens, indexed)
            if (baseScore <= 0.0) return@mapNotNull null
            val subRoleBoost = if (normalizedSubRole != null && indexed.law.document.rulesByRole.containsKey(normalizedSubRole)) 1.25 else 1.0
            val bestQa = findBestQa(qTokens, indexed.law.document.qa, normalizedContract)
            RankedLawMatch(indexed.law, baseScore * subRoleBoost, bestQa)
        }.sortedByDescending { it.score }
            .take(topK)

        val top = ranked.firstOrNull()?.law?.document
        val needsClarification = normalizedContract == null &&
            top != null &&
            top.rulesByContract.size >= 2 &&
            !queryMentionsContract(query)

        val clarifyingQuestion = if (needsClarification) {
            top.clarifyingQuestion.ifBlank {
                "Per darti la risposta esatta su \"${top.title}\", che tipo di contratto hai (Tempo indeterminato, TD 30/06, TD 31/08 o Supplenza breve)?"
            }
        } else {
            null
        }

        return SchoolLawSearchResult(
            matches = ranked,
            needsClarification = needsClarification,
            clarifyingQuestion = clarifyingQuestion,
        )
    }

    private fun bm25Score(queryTokens: List<String>, doc: IndexedDoc): Double {
        if (queryTokens.isEmpty()) return 0.0
        var total = 0.0
        val k1 = 1.5
        val b = 0.75
        for (term in queryTokens) {
            val tf = doc.termFreqs[term] ?: continue
            val idf = idfCache[term] ?: continue
            val denom = tf + k1 * (1.0 - b + b * (doc.length / avgDocLen))
            total += idf * ((tf * (k1 + 1.0)) / denom)
        }
        return total
    }

    private fun findBestQa(
        queryTokens: List<String>,
        qaList: List<LawQaItem>,
        contract: String?,
    ): LawQaItem? = qaList.maxByOrNull { qa ->
        val qaTokens = tokenize("${qa.question} ${qa.answer}")
        val overlap = queryTokens.count { it in qaTokens }
        val contractBoost = if (contract != null && qa.appliesToContract.equals(contract, ignoreCase = true)) 2 else 0
        overlap + contractBoost
    }?.takeIf { qa ->
        val qaTokens = tokenize(qa.question)
        queryTokens.any { it in qaTokens }
    }

    private fun queryMentionsContract(query: String): Boolean {
        val q = query.lowercase()
        return q.contains("ruolo") ||
            q.contains("indeterminat") ||
            q.contains("30/06") ||
            q.contains("31/08") ||
            q.contains("supplenza breve") ||
            q.contains("determinat")
    }

    private fun tokenize(text: String): List<String> =
        text.lowercase()
            .replace(Regex("[^a-z0-9àèéìòù/]+"), " ")
            .split(' ')
            .filter { it.length >= 2 && it !in stopWords }

    private data class IndexedDoc(
        val law: ClassifiedLaw,
        val termFreqs: Map<String, Double>,
        val length: Double,
    )

    companion object {
        const val DEFAULT_TOP_K = 3
    }
}
