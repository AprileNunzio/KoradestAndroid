package com.nunziotech.koradest.core.ai.orchestrator.providers

import com.nunziotech.koradest.core.ai.api.AiContextProvider
import com.nunziotech.koradest.core.ai.api.AiContextSlice
import com.nunziotech.koradest.core.ai.api.AiDomain
import com.nunziotech.koradest.core.domain.calc.FamilyBudget
import com.nunziotech.koradest.core.domain.repository.BudgetRepository
import com.nunziotech.koradest.core.domain.repository.FamilyPlanRepository
import com.nunziotech.koradest.core.domain.repository.NoipaRepository
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

private fun formatEuro(cents: Long): String {
    val nf = NumberFormat.getCurrencyInstance(Locale.ITALY)
    return nf.format(cents / 100.0)
}

@Singleton
class BudgetAiContextProvider @Inject constructor(
    private val budget: BudgetRepository,
    private val plans: FamilyPlanRepository,
    private val noipa: NoipaRepository,
) : AiContextProvider {

    override val domain: AiDomain = AiDomain.BUDGET

    override suspend fun build(query: String, today: LocalDate): AiContextSlice {
        val entries = budget.observeEntries().first()
        val plan = plans.observe().first()
        val snapshot = noipa.observeSnapshot().first()
        val archive = noipa.observeArchive().first()
        val ledger = FamilyBudget.ledger(entries, snapshot, archive, plan, today)
        val picture = FamilyBudget.picture(ledger, plan, YearMonth.from(today), today)
        val facts = mapOf(
            "received" to formatEuro(picture.receivedCents),
            "expected" to formatEuro(picture.expectedCents),
            "spent" to formatEuro(picture.spentCents),
            "toPay" to formatEuro(picture.toPayCents),
            "available" to formatEuro(picture.availableCents),
            "daily" to formatEuro(picture.dailyCents),
        )
        val summary = buildString {
            appendLine("Riepilogo bilancio del mese corrente:")
            appendLine("- Entrate incassate: ${facts["received"]} (attese: ${facts["expected"]})")
            appendLine("- Spese registrate: ${facts["spent"]} (da pagare: ${facts["toPay"]})")
            appendLine("- Disponibile reale: ${facts["available"]} (${facts["daily"]}/giorno)")
        }.trim()
        return AiContextSlice(domain = domain, verifiedFacts = facts, conciseSummary = summary)
    }
}

@Singleton
class LeaseAiContextProvider @Inject constructor(
    private val budget: BudgetRepository,
    private val plans: FamilyPlanRepository,
    private val noipa: NoipaRepository,
) : AiContextProvider {

    override val domain: AiDomain = AiDomain.LEASE

    override suspend fun build(query: String, today: LocalDate): AiContextSlice {
        val plan = plans.observe().first()
        if (plan.leases.isEmpty()) {
            return AiContextSlice(
                domain = domain,
                verifiedFacts = emptyMap(),
                conciseSummary = "Non risulta alcun contratto di affitto registrato in Bilancio > Casa e Debiti.",
            )
        }
        val entries = budget.observeEntries().first()
        val snapshot = noipa.observeSnapshot().first()
        val archive = noipa.observeArchive().first()
        val ledger = FamilyBudget.ledger(entries, snapshot, archive, plan, today)
        val facts = mutableMapOf<String, String>()
        val summary = buildString {
            plan.leases.forEachIndexed { idx, lease ->
                val s = com.nunziotech.koradest.core.domain.calc.LeaseInsights.summarize(lease, ledger, today, plan)
                facts["lease_${idx}_monthly"] = formatEuro(lease.monthlyCents)
                facts["lease_${idx}_paidYear"] = formatEuro(s.paidThisYearCents)
                appendLine("${lease.name}: ${formatEuro(lease.monthlyCents)}/mese · prossima scadenza ${lease.nextDue}")
                appendLine("- Pagato quest'anno: ${formatEuro(s.paidThisYearCents)}")
                s.noticeDeadline?.let { appendLine("- Termine disdetta: $it") }
                s.nextIncreaseOn?.let { on ->
                    s.rentAfterIncreaseCents?.let { cents ->
                        facts["lease_${idx}_nextRent"] = formatEuro(cents)
                        appendLine("- Prossimo aggiornamento ISTAT: $on (${formatEuro(cents)})")
                    }
                }
                if (s.utilitiesMonthlyCents > 0L) {
                    facts["lease_${idx}_totalHousing"] = formatEuro(s.totalHousingMonthlyCents)
                    appendLine("- Totale casa con utenze: ${formatEuro(s.totalHousingMonthlyCents)}/mese")
                }
            }
        }.trim()
        return AiContextSlice(domain = domain, verifiedFacts = facts, conciseSummary = summary)
    }
}

@Singleton
class NoipaAiContextProvider @Inject constructor(
    private val noipa: NoipaRepository,
) : AiContextProvider {

    override val domain: AiDomain = AiDomain.NOIPA

    override suspend fun build(query: String, today: LocalDate): AiContextSlice {
        val snapshot = noipa.observeSnapshot().first()
        val latest = snapshot.payslips.maxByOrNull { it.referenceMonth }
        val upcoming = snapshot.upcomingPayments.sortedBy { it.payableOn }.take(3)
        val facts = mutableMapOf<String, String>()
        val summary = buildString {
            if (latest != null) {
                facts["latest_net"] = formatEuro(latest.netCents)
                appendLine("Ultimo cedolino (${latest.referenceMonth}): netto ${formatEuro(latest.netCents)}")
            } else {
                appendLine("Nessun cedolino NoiPA ancora sincronizzato.")
            }
            if (upcoming.isNotEmpty()) {
                appendLine("Prossimi pagamenti:")
                upcoming.forEachIndexed { idx, p ->
                    facts["upcoming_$idx"] = formatEuro(p.netCents)
                    appendLine("- ${p.payableOn ?: "data da confermare"}: ${formatEuro(p.netCents)} (${p.installment})")
                }
            }
        }.trim()
        return AiContextSlice(domain = domain, verifiedFacts = facts, conciseSummary = summary)
    }
}
