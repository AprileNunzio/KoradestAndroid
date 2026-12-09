@file:UseSerializers(LocalDateSerializer::class)

package com.nunziotech.koradest.core.model

import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

@Serializable
data class ContractInstallmentSummary(
    val installment: String,
    val periodStart: String,
    val periodEnd: String,
    val grossLabel: String,
)

@Serializable
data class ContractVsgEntry(
    val description: String,
    val periodStart: String,
    val periodEnd: String,
)

@Serializable
data class ContractDetail(
    val contractId: String,
    val contractCode: String = "",
    val contractType: String = "",
    val sidiServiceCode: String = "",
    val processingStatus: String = "",
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val contractDate: LocalDate? = null,
    val protocolNumber: String = "",
    val actualHours: String = "",
    val ordinaryChairHours: String = "",
    val extraChairHours: String = "",
    val supportFlag: String = "",
    val termination: String = "",
    val vacationDays: String = "",
    val sadoPayment: String = "",
    val installments: List<ContractInstallmentSummary> = emptyList(),
    val vsgEntries: List<ContractVsgEntry> = emptyList(),
)

@Serializable
data class SeverancePeriodLine(
    val period: String,
    val hours: String,
    val presence: String,
    val basePay: String,
    val rpdCia: String,
    val otherAllowances: String,
    val thirteenthQuota: String,
)

@Serializable
data class SeveranceDetail(
    val tfrId: String,
    val lines: List<SeverancePeriodLine> = emptyList(),
)
