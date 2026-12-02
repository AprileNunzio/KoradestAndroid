package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.VaultDocument
import java.util.Locale

enum class SearchSection {
    PAYSLIP,
    PAYMENT,
    BUDGET,
    ABSENCE,
    SERVICE,
    TITLE,
    VAULT,
    SCHOOL,
}

data class SearchHit(
    val id: String,
    val section: SearchSection,
    val title: String,
    val subtitle: String,
    val amountCents: Long? = null,
)

object GlobalSearch {

    private const val MinQueryLength = 2
    private const val MaxPerSection = 8

    fun tokenize(query: String): List<String> = query
        .trim()
        .lowercase(Locale.ROOT)
        .split(Regex("\\s+"))
        .filter { it.length >= MinQueryLength }

    fun matches(tokens: List<String>, vararg fields: String): Boolean {
        if (tokens.isEmpty()) return false
        val haystack = fields.joinToString(" ").lowercase(Locale.ROOT)
        return tokens.all { it in haystack }
    }

    fun searchCore(
        query: String,
        noipa: NoipaSnapshot,
        archive: NoipaArchive,
        budgetEntries: List<BudgetEntry>,
        absences: List<Absence>,
        vaultDocuments: List<VaultDocument>,
    ): List<SearchHit> {
        val tokens = tokenize(query)
        if (tokens.isEmpty()) return emptyList()
        val hits = mutableListOf<SearchHit>()

        noipa.payslips
            .filter { p ->
                matches(
                    tokens,
                    p.referenceMonth.toString(),
                    p.issueType,
                    p.administration,
                    p.earnings.joinToString(" ") { it.description },
                    p.deductions.joinToString(" ") { it.description },
                )
            }
            .take(MaxPerSection)
            .forEach { p ->
                hits += SearchHit(
                    id = "payslip:${p.id}",
                    section = SearchSection.PAYSLIP,
                    title = "${p.referenceMonth} · ${p.issueType.ifBlank { p.administration }}",
                    subtitle = p.administration,
                    amountCents = p.netCents,
                )
            }

        noipa.upcomingPayments
            .filter { u -> matches(tokens, u.installment, u.status, u.orderNumber, u.sidiCode, u.payableOn?.toString().orEmpty()) }
            .take(MaxPerSection)
            .forEach { u ->
                hits += SearchHit(
                    id = "upcoming:${u.installment}:${u.orderNumber}",
                    section = SearchSection.PAYMENT,
                    title = u.installment,
                    subtitle = listOfNotNull(u.status.takeIf { it.isNotBlank() }, u.payableOn?.toString()).joinToString(" · "),
                    amountCents = u.netCents,
                )
            }

        archive.payments
            .filter { p ->
                matches(
                    tokens,
                    p.reference.installment,
                    p.orderNumber,
                    p.bank,
                    p.receipt,
                    p.payableOn?.toString().orEmpty(),
                    p.contracts.flatten().joinToString(" "),
                )
            }
            .take(MaxPerSection)
            .forEach { p ->
                hits += SearchHit(
                    id = "payment:${p.reference.enrolment}:${p.reference.installment}:${p.reference.emission}",
                    section = SearchSection.PAYMENT,
                    title = "${p.reference.installment} · ${p.orderNumber.ifBlank { p.bank }}",
                    subtitle = listOfNotNull(p.payableOn?.toString(), p.collectedOn?.toString()).joinToString(" → "),
                    amountCents = p.netCents,
                )
            }

        budgetEntries
            .filter { e -> matches(tokens, e.description, e.notes, e.category.name, e.date.toString()) }
            .take(MaxPerSection)
            .forEach { e ->
                hits += SearchHit(
                    id = "budget:${e.id}",
                    section = SearchSection.BUDGET,
                    title = e.description.ifBlank { e.category.name },
                    subtitle = listOfNotNull(e.date.toString(), e.notes.takeIf { it.isNotBlank() }).joinToString(" · "),
                    amountCents = e.amountCents,
                )
            }

        absences
            .filter { a ->
                matches(tokens, a.category.name, a.certificateProtocol, a.notes, a.startDate.toString(), a.endDate.toString())
            }
            .take(MaxPerSection)
            .forEach { a ->
                hits += SearchHit(
                    id = "absence:${a.id}",
                    section = SearchSection.ABSENCE,
                    title = "${a.startDate} → ${a.endDate}",
                    subtitle = listOfNotNull(a.certificateProtocol.takeIf { it.isNotBlank() }, a.notes.takeIf { it.isNotBlank() })
                        .joinToString(" · ")
                        .ifBlank { a.category.name },
                )
            }

        vaultDocuments
            .filter { d -> matches(tokens, d.title, d.category.name, d.notes, d.expiresOn?.toString().orEmpty()) }
            .take(MaxPerSection)
            .forEach { d ->
                hits += SearchHit(
                    id = "vault:${d.id}",
                    section = SearchSection.VAULT,
                    title = d.title,
                    subtitle = listOfNotNull(d.expiresOn?.toString(), d.notes.takeIf { it.isNotBlank() })
                        .joinToString(" · ")
                        .ifBlank { d.category.name },
                )
            }

        return hits
    }
}
