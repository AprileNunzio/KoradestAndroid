package com.nunziotech.koradest.core.domain.calc

/**
 * Categoria semantica di una singola voce del cedolino NoiPA, usata per offrire
 * spiegazioni chiare in linguaggio semplice (e riferimenti normativi per gli esperti).
 */
enum class PayslipLineTopic {
    BASE_PAY,
    IIS,
    RPD,
    CIA,
    CONTRACT_VACANCY,
    THIRTEENTH_MONTH,
    ARREARS_OR_ADJUSTMENT,
    SOCIAL_SECURITY,
    CREDIT_FUND,
    IRPEF,
    REGIONAL_SURTAX,
    MUNICIPAL_SURTAX,
    TAX_CREDIT_OR_BONUS,
    LOAN,
    UNION_FEE,
    ESPERO_FUND,
    TFR_TFS,
    GENERIC,
}

/**
 * Traduce la descrizione tecnica di una voce NoiPA in un [PayslipLineTopic] comprensibile.
 */
object PayslipLineExplainer {

    private val Rules: List<Pair<PayslipLineTopic, List<String>>> = listOf(
        PayslipLineTopic.BASE_PAY to listOf("stipendio tabellare", "stipendio base", "stipendio", "assegni fissi"),
        PayslipLineTopic.IIS to listOf("indennita integrativa", "indennità integrativa", "i.i.s."),
        PayslipLineTopic.RPD to listOf("retribuzione prof", "r.p.d.", "retrib. prof"),
        PayslipLineTopic.CIA to listOf("compenso indiv", "c.i.a.", "comp. indiv"),
        PayslipLineTopic.CONTRACT_VACANCY to listOf("vacanza contrattuale", "i.v.c.", "ivc"),
        PayslipLineTopic.THIRTEENTH_MONTH to listOf("tredicesima", "13^", "13a mens"),
        PayslipLineTopic.ARREARS_OR_ADJUSTMENT to listOf("arretrat", "conguaglio", "recupero", "riequilibrio"),
        PayslipLineTopic.ESPERO_FUND to listOf("espero", "previdenza complementare"),
        PayslipLineTopic.CREDIT_FUND to listOf("fondo credito", "opera previdenza", "ex enpas", "0,35"),
        PayslipLineTopic.SOCIAL_SECURITY to listOf("inps", "ex inpdap", "contributo previdenziale", "ritenute previdenziali", "f.p.c.", "pension"),
        PayslipLineTopic.REGIONAL_SURTAX to listOf("addizionale regionale", "add. regionale", "add.le reg"),
        PayslipLineTopic.MUNICIPAL_SURTAX to listOf("addizionale comunale", "add. comunale", "add.le com"),
        PayslipLineTopic.IRPEF to listOf("irpef", "ritenuta fiscale", "ritenute fiscali", "imposta lorda", "tassazione separata"),
        PayslipLineTopic.TAX_CREDIT_OR_BONUS to listOf("detrazione", "detrazioni", "trattamento integrativo", "bonus", "esonero ivs"),
        PayslipLineTopic.LOAN to listOf("cessione del quinto", "piccolo prestito", "delegazione", "prestito", "mutuo"),
        PayslipLineTopic.UNION_FEE to listOf("sindacat", "quota sindacale", "flc", "cisl", "uil", "snals", "gilda", "anief"),
        PayslipLineTopic.TFR_TFS to listOf("tfr", "tfs", "buonuscita", "fine rapporto", "fine servizio"),
    )

    fun classify(description: String): PayslipLineTopic {
        val lower = description.trim().lowercase()
        if (lower.isEmpty()) return PayslipLineTopic.GENERIC
        return Rules.firstOrNull { (_, keywords) -> keywords.any { it in lower } }?.first
            ?: PayslipLineTopic.GENERIC
    }
}
