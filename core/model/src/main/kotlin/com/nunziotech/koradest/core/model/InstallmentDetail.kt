@file:UseSerializers(LocalDateSerializer::class)

package com.nunziotech.koradest.core.model

import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

@Serializable
data class InstallmentDetailLine(
    val description: String,
    val amountCents: Long,
)

@Serializable
data class InstallmentDetail(
    val periodKey: String,
    val contractCode: String = "",
    val periodStart: LocalDate? = null,
    val periodEnd: LocalDate? = null,
    val processingStatus: String = "",
    val payableOn: LocalDate? = null,
    val schoolAuthDate: LocalDate? = null,
    val expenseAuthDate: LocalDate? = null,
    val spendingCode: String = "",
    val budgetChapter: String = "",
    val grossCents: Long? = null,
    val employeeSocialCents: Long? = null,
    val employerSocialCents: Long? = null,
    val irapCents: Long? = null,
    val taxWithholdingCents: Long? = null,
    val adjustmentCents: Long? = null,
    val earnings: List<InstallmentDetailLine> = emptyList(),
    val withholdings: List<InstallmentDetailLine> = emptyList(),
    val reductions: List<InstallmentDetailLine> = emptyList(),
    val adjustments: List<InstallmentDetailLine> = emptyList(),
) {
    val estimatedNetCents: Long?
        get() {
            val gross = grossCents ?: return null
            val social = employeeSocialCents ?: 0L
            val tax = taxWithholdingCents ?: 0L
            val adj = adjustmentCents ?: 0L
            return (gross - social - tax + adj).coerceAtLeast(0L)
        }
}
