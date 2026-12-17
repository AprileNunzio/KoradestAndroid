package com.nunziotech.koradest.core.model

import kotlinx.serialization.Serializable

@Serializable
data class AnnualWithholdingEntry(
    val code: String = "",
    val label: String,
    val amountCents: Long,
)

@Serializable
data class PaymentSelfDeclaration(
    val id: String,
    val year: Int,
    val periodLabel: String = "",
    val title: String = "",
    val amountCents: Long = 0L,
    val available: Boolean = true,
)

@Serializable
data class NoipaAccessEvent(
    val timestamp: String,
    val channel: String = "",
    val outcome: String = "",
    val source: String = "",
)

@Serializable
data class NoipaAccountSecurity(
    val emailValidated: Boolean? = null,
    val phoneValidated: Boolean? = null,
    val otpEnabled: Boolean? = null,
    val securityLevel: String = "",
    val lastLogin: String = "",
    val recentAccesses: List<NoipaAccessEvent> = emptyList(),
)

@Serializable
data class NoipaSupportRequest(
    val id: String,
    val protocol: String = "",
    val date: String = "",
    val area: String = "",
    val topic: String = "",
    val status: String = "",
    val summary: String = "",
    val typeCode: String = "",
    val administrationCode: String = "",
    val insuranceCompany: String = "",
    val insuranceContractCode: String = "",
    val insuranceAmountCents: Long = 0L,
    val ibanMasked: String = "",
)

@Serializable
data class NoipaNewsItem(
    val id: String,
    val title: String,
    val date: String = "",
    val summary: String = "",
)

@Serializable
data class NoipaFiscalYearInfo(
    val fiscalYear: Int,
    val availableYears: List<Int> = emptyList(),
)

@Serializable
data class NoipaDelegationItem(
    val id: String,
    val year: Int = 0,
    val code: String = "",
    val category: String = "",
    val provider: String = "",
    val contractCode: String = "",
    val status: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val amountCents: Long = 0L,
)

@Serializable
data class NoipaCollectingContract(
    val id: String,
    val administration: String = "",
    val qualification: String = "",
    val contractDescription: String = "",
    val paymentMode: String = "",
    val bankName: String = "",
    val ibanMasked: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val status: String = "",
)

@Serializable
data class NoipaTaxonomyOption(
    val code: String,
    val label: String,
)

@Serializable
data class NoipaSupportTaxonomy(
    val requestTypes: List<NoipaTaxonomyOption> = emptyList(),
    val administrations: List<NoipaTaxonomyOption> = emptyList(),
)
