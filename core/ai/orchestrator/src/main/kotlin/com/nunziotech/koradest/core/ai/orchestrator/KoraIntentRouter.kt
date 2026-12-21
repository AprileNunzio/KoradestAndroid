package com.nunziotech.koradest.core.ai.orchestrator

import com.nunziotech.koradest.core.ai.api.AiDomain

/** Lightweight local intent router mapping user queries to the right Koradest domain(s). */
object KoraIntentRouter {

    fun detectDomains(query: String, hint: AiDomain? = null): List<AiDomain> {
        if (hint != null && hint != AiDomain.GENERAL) return listOf(hint)
        val q = query.lowercase()
        val matched = mutableListOf<AiDomain>()
        if (q.containsAny("affitto", "casa", "canone", "istat", "disdetta", "deposito", "cauzione", "conguaglio")) {
            matched += AiDomain.LEASE
        }
        if (q.containsAny("bilancio", "saldo", "spesa", "spese", "budget", "conto", "moviment", "risparm", "disponibil")) {
            matched += AiDomain.BUDGET
        }
        if (q.containsAny("noipa", "stipendio", "cedolino", "rata", "pagamento", "arretrat", "netto", "lordo")) {
            matched += AiDomain.NOIPA
        }
        if (q.containsAny("assenz", "malatti", "ferie", "permess", "conged", "104")) {
            matched += AiDomain.ABSENCES
        }
        if (q.containsAny("puntegg", "carriera", "graduatori", "gps", "serviz", "ricostruzione")) {
            matched += AiDomain.CAREER_SCORING
        }
        if (q.containsAny("730", "detrazion", "irpef", "tasse", "fisc", "cedolare", "cu")) {
            matched += AiDomain.TAX_730
        }
        if (q.containsAny("legge", "leggi", "normativ", "ccnl", "articolo", "circolare", "decreto", "diritto")) {
            matched += AiDomain.SCHOOL_LAWS
        }
        return if (matched.isEmpty()) listOf(AiDomain.GENERAL) else matched.distinct()
    }

    private fun String.containsAny(vararg keywords: String): Boolean = keywords.any { contains(it) }
}
