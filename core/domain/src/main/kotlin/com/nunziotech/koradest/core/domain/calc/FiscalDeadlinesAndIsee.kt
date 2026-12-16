package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.LoanKind
import com.nunziotech.koradest.core.model.StaffCategory
import com.nunziotech.koradest.core.model.TaxCertificate
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class DeadlineUrgency { URGENT, SOON, UPCOMING }

data class FiscalDeadline(
    val id: String,
    val title: String,
    val description: String,
    val dueDate: LocalDate,
    val daysRemaining: Long,
    val urgency: DeadlineUrgency,
    val legalReference: String,
)

data class IseeChecklistItem(
    val id: String,
    val title: String,
    val detail: String,
    val ready: Boolean,
)

data class IseeChecklistSummary(
    val estimatedAccountsBalanceCents: Long,
    val residualMortgageCents: Long,
    val accountsCount: Int,
    val items: List<IseeChecklistItem>,
)

/**
 * Generates personalized Italian fiscal & school deadlines and DSU ISEE checklist.
 */
object FiscalDeadlinesAndIsee {

    fun upcomingDeadlines(
        today: LocalDate,
        person: FiscalPersonContext,
        plan: FamilyPlan,
        hasMultiCu: Boolean,
    ): List<FiscalDeadline> {
        val list = mutableListOf<FiscalDeadline>()
        val isTeacher = (person.schoolProfile?.staffCategory ?: person.currentService?.staffCategory) == StaffCategory.TEACHER
        val contract = person.currentService?.contract ?: person.schoolProfile?.contractType
        val hasChildren = person.dependents.any { it.isChild }

        fun nextOccurrence(month: Int, day: Int): LocalDate {
            val candidate = LocalDate.of(today.year, month, day)
            return if (candidate.isBefore(today)) candidate.plusYears(1) else candidate
        }

        fun addDeadline(id: String, title: String, desc: String, date: LocalDate, ref: String) {
            val days = ChronoUnit.DAYS.between(today, date)
            if (days < 0L || days > 365L) return
            val urgency = when {
                days <= 15L -> DeadlineUrgency.URGENT
                days <= 45L -> DeadlineUrgency.SOON
                else -> DeadlineUrgency.UPCOMING
            }
            list += FiscalDeadline(id, title, desc, date, days, urgency, ref)
        }

        // 1. Rinnovo ISEE (28 febbraio)
        if (hasChildren || plan.fiscalDossier.isee.valueCents != null) {
            addDeadline(
                id = "dl_isee_feb28",
                title = "Rinnovo ISEE (Assegno Unico)",
                desc = "Presenta la DSU su inps.it entro il 28 febbraio per non scendere automaticamente alla fascia minima dell'Assegno Unico da marzo.",
                date = nextOccurrence(2, 28),
                ref = "D.Lgs. 230/2021 · D.P.C.M. 159/2013",
            )
        }

        // 2. Disponibilità CU NoiPA & INPS (16 marzo)
        addDeadline(
            id = "dl_cu_mar16",
            title = "Disponibilità Certificazione Unica (CU)",
            desc = "Scarica la CU su NoiPA (e su INPS se hai percepito NASpI) per preparare il 730 e controllare le ritenute.",
            date = nextOccurrence(3, 16),
            ref = "D.P.R. 322/1998",
        )

        // 3. Scadenza 730 precompilato / CAF (30 settembre)
        addDeadline(
            id = "dl_730_sep30",
            title = "Presentazione Modello 730",
            desc = "Presenta il 730 (da maggio al 30 settembre) per recuperare spese mediche, mutuo, affitto, Fondo Espero o gestire eventuali conguagli.",
            date = nextOccurrence(9, 30),
            ref = "D.Lgs. 175/2014 (730 Precompilato)",
        )

        // 4. Carta del Docente scadenza biennale (31 agosto)
        if (isTeacher && contract in setOf(ContractType.PERMANENT, ContractType.FIXED_TERM_UNTIL_31_AUGUST, ContractType.FIXED_TERM_UNTIL_30_JUNE)) {
            addDeadline(
                id = "dl_carta_docente_aug31",
                title = "Scadenza residuo Carta del Docente",
                desc = "Controlla eventuali importi residui dell'anno scolastico precedente: dopo il 31 agosto del secondo anno scadono.",
                date = nextOccurrence(8, 31),
                ref = "L. 107/2015 art. 1 c.121",
            )
        }

        // 5. Finestra domanda NASpI (entro 68 giorni dal 30 giugno per precari)
        if (contract in setOf(ContractType.FIXED_TERM_UNTIL_30_JUNE, ContractType.SHORT_SUBSTITUTION)) {
            val naspiDeadline = nextOccurrence(6, 30).plusDays(68)
            addDeadline(
                id = "dl_naspi_68d",
                title = "Finestra domanda NASpI (68 giorni)",
                desc = "Alla cessazione del contratto al 30 giugno invia la domanda NASpI su inps.it entro 8 giorni per non perdere giorni di indennità (termine massimo 68 giorni).",
                date = naspiDeadline,
                ref = "D.Lgs. 22/2015 art. 6",
            )
        }

        // 6. Secondo acconto IRPEF (30 novembre, se multi-CU)
        if (hasMultiCu) {
            addDeadline(
                id = "dl_acconto_nov30",
                title = "Controllo 2° acconto IRPEF (Multi-CU)",
                desc = "Se dal 730 è emerso un debito IRPEF da più CU, verifica l'eventuale trattenuta dell'acconto sul cedolino NoiPA di novembre.",
                date = nextOccurrence(11, 30),
                ref = "D.P.R. 600/1973",
            )
        }

        // 7. Chiusura anno fiscale (31 dicembre)
        addDeadline(
            id = "dl_year_end_dec31",
            title = "Ultimo giorno spese 730 & Fondo Espero",
            desc = "Le spese sanitarie, scolastiche e i versamenti volontari al Fondo Espero vanno pagati entro il 31 dicembre per rientrare nel 730 dell'anno prossimo.",
            date = nextOccurrence(12, 31),
            ref = "Principio di cassa · Art. 15 TUIR",
        )

        return list.sortedBy { it.dueDate }
    }

    fun buildIseeChecklist(
        plan: FamilyPlan,
        person: FiscalPersonContext,
        certificates: List<TaxCertificate>,
    ): IseeChecklistSummary {
        val accountsBalance = plan.accounts.sumOf { it.openingCents }
        val residualMortgage = plan.loans
            .filter { it.kind == LoanKind.MORTGAGE }
            .sumOf { it.residualCents }
        val hasCu = certificates.isNotEmpty()
        val hasLease = plan.leases.isNotEmpty()

        val items = listOf(
            IseeChecklistItem(
                id = "isee_id",
                title = "Documenti e Codici Fiscali del nucleo",
                detail = if (person.dependents.isNotEmpty()) {
                    "Rilevati ${person.dependents.size} familiari in Anagrafica: verifica che tutti i CF siano inseriti."
                } else {
                    "Servono Carta d'Identità e Codice Fiscale di tutti i componenti conviventi."
                },
                ready = person.birthDate != null,
            ),
            IseeChecklistItem(
                id = "isee_accounts",
                title = "Saldo e Giacenza Media conti / carte IBAN al 31/12",
                detail = if (plan.accounts.isNotEmpty()) {
                    "Hai ${plan.accounts.size} conti registrati nel Bilancio (saldo stimato ${formatEuro(accountsBalance)}). Scarica l'attestazione ISEE ufficiale dalla tua banca."
                } else {
                    "Richiedi alla banca/Poste il documento 'Giacenza media ai fini ISEE' per ogni conto, libretto, Postepay Evolution o buono postale."
                },
                ready = plan.accounts.isNotEmpty(),
            ),
            IseeChecklistItem(
                id = "isee_cu",
                title = "Certificazione Unica (CU) di 2 anni prima",
                detail = if (hasCu) {
                    "CU NoiPA già presenti in Koradest (${certificates.size} anni). Ricorda di includere eventuali CU INPS."
                } else {
                    "Per l'ISEE si usano i redditi e i patrimoni riferiti al secondo anno solare precedente (es. 2024 per ISEE 2026)."
                },
                ready = hasCu,
            ),
            IseeChecklistItem(
                id = "isee_home",
                title = if (hasLease) "Contratto di affitto registrato" else "Visura catastale e residuo mutuo al 31/12",
                detail = if (hasLease) {
                    "Serve il protocollo di registrazione del contratto di locazione e il canone annuo."
                } else if (residualMortgage > 0L) {
                    "Mutuo residuo registrato nel Bilancio: ${formatEuro(residualMortgage)} (riduce il patrimonio immobiliare ISEE)."
                } else {
                    "Se hai casa di proprietà servono rendita catastale e quota capitale residua del mutuo al 31/12."
                },
                ready = hasLease || residualMortgage > 0L,
            ),
            IseeChecklistItem(
                id = "isee_vehicles",
                title = "Targhe auto e moto (> 500cc)",
                detail = "Annota le targhe di tutti i veicoli intestati ai componenti del nucleo alla data della DSU.",
                ready = false,
            ),
        )

        return IseeChecklistSummary(
            estimatedAccountsBalanceCents = accountsBalance,
            residualMortgageCents = residualMortgage,
            accountsCount = plan.accounts.size,
            items = items,
        )
    }

    private fun formatEuro(cents: Long): String {
        val whole = cents / 100L
        val dec = (cents % 100L).toString().padStart(2, '0')
        return "$whole,$dec €"
    }
}
