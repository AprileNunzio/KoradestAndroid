package com.nunziotech.koradest.feature.noipa.salary

import androidx.annotation.StringRes
import com.nunziotech.koradest.core.model.SalaryComponentKey
import com.nunziotech.koradest.feature.noipa.R

@StringRes
internal fun SalaryComponentKey.label(): Int = when (this) {
    SalaryComponentKey.QUALIFICATION -> R.string.noipa_salary_qualification
    SalaryComponentKey.OTHER_ALLOWANCES -> R.string.noipa_salary_other_allowances
    SalaryComponentKey.OVERTIME -> R.string.noipa_salary_overtime
    SalaryComponentKey.OTHER_ACCESSORY -> R.string.noipa_salary_other_accessory
    SalaryComponentKey.ARREARS_CREDIT -> R.string.noipa_salary_arrears_credit
    SalaryComponentKey.OTHER_ADJUSTMENTS_CREDIT -> R.string.noipa_salary_adjustments_credit
    SalaryComponentKey.FAMILY_ALLOWANCE -> R.string.noipa_salary_family_allowance
    SalaryComponentKey.TAX_RELIEF -> R.string.noipa_salary_tax_relief
    SalaryComponentKey.SOCIAL_SECURITY -> R.string.noipa_salary_social_security
    SalaryComponentKey.TAX -> R.string.noipa_salary_tax
    SalaryComponentKey.SURTAXES -> R.string.noipa_salary_surtaxes
    SalaryComponentKey.LOANS -> R.string.noipa_salary_loans
    SalaryComponentKey.INSURANCE -> R.string.noipa_salary_insurance
    SalaryComponentKey.MANDATORY_RECOVERIES -> R.string.noipa_salary_recoveries
    SalaryComponentKey.ARREARS_DEBIT -> R.string.noipa_salary_arrears_debit
    SalaryComponentKey.OTHER_WITHHOLDINGS -> R.string.noipa_salary_other_withholdings
    SalaryComponentKey.OTHER_ADJUSTMENTS_DEBIT -> R.string.noipa_salary_adjustments_debit
}
