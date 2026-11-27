package com.nunziotech.koradest.feature.noipa.payroll

import androidx.annotation.StringRes
import com.nunziotech.koradest.core.model.SchoolPayrollSection
import com.nunziotech.koradest.feature.noipa.R

@StringRes
internal fun SchoolPayrollSection.label(): Int = when (this) {
    SchoolPayrollSection.INSTALLMENTS -> R.string.noipa_payroll_installments
    SchoolPayrollSection.CONTRACTS -> R.string.noipa_payroll_contracts
    SchoolPayrollSection.PAYMENTS -> R.string.noipa_payroll_payments
    SchoolPayrollSection.SEVERANCE -> R.string.noipa_payroll_severance
}
