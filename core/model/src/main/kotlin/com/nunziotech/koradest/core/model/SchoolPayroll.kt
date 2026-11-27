package com.nunziotech.koradest.core.model

enum class SchoolPayrollSection { INSTALLMENTS, CONTRACTS, PAYMENTS, SEVERANCE }

data class SchoolPayrollRow(
    val section: SchoolPayrollSection,
    val cells: List<String>,
    val detailRef: List<String>,
)
