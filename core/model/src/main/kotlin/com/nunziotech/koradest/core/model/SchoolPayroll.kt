package com.nunziotech.koradest.core.model

import kotlinx.serialization.Serializable

enum class SchoolPayrollSection { INSTALLMENTS, CONTRACTS, PAYMENTS, SEVERANCE }

@Serializable
data class SchoolPayrollRow(
    val section: SchoolPayrollSection,
    val cells: List<String>,
    val detailRef: List<String>,
    val year: Int = 0,
)
