package com.nunziotech.koradest.core.payslip

internal object PayslipCodeCatalog {

    private val ByCode = mapOf(
        "750/264" to PayslipCategory.INTEGRATIVE_INDEMNITY,
        "674/A1B" to PayslipCategory.ACCESSORY_PAY,
        "800/XF8" to PayslipCategory.LOAN_ASSIGNMENT,
        "800/A14" to PayslipCategory.REGIONAL_SURTAX,
        "800/CC0" to PayslipCategory.MUNICIPAL_SURTAX_ADVANCE,
        "800/CC1" to PayslipCategory.MUNICIPAL_SURTAX_BALANCE,
        "800/163" to PayslipCategory.TAX_RETURN_BALANCE,
        "800/164" to PayslipCategory.TAX_RETURN_FIRST_ADVANCE,
        "800/161" to PayslipCategory.TAX_RETURN_SECOND_ADVANCE,
        "800/103" to PayslipCategory.CURRENT_YEAR_DIFFERENCES,
    )

    private val ByDescription = listOf(
        Regex("\\bSTIPENDIO TABELLARE\\b") to PayslipCategory.BASE_SALARY,
        Regex("\\bCONGLOBATA\\b") to PayslipCategory.INTEGRATIVE_INDEMNITY,
        Regex("\\bCOMPENSO INDIVIDUALE ACCESSORIO\\b") to PayslipCategory.ACCESSORY_PAY,
        Regex("\\bPOSIZIONE ECONOMICA\\b") to PayslipCategory.ECONOMIC_POSITION,
        Regex("\\bTREDICESIMA\\b") to PayslipCategory.THIRTEENTH,
        Regex("\\bARRETRATI?\\b") to PayslipCategory.ARREARS,
        Regex("\\bDIFFERENZE ANNO CORRENTE\\b") to PayslipCategory.CURRENT_YEAR_DIFFERENCES,
        Regex("\\bINPDAP\\b|\\bINPS\\b") to PayslipCategory.PENSION_CONTRIBUTION,
        Regex("\\bFONDO CREDITO\\b") to PayslipCategory.CREDIT_FUND,
        Regex("^TFR\\b") to PayslipCategory.SEVERANCE_CONTRIBUTION,
        Regex("\\bIRPEF\\b") to PayslipCategory.PERSONAL_INCOME_TAX,
        Regex("\\bESPERO\\b") to PayslipCategory.SUPPLEMENTARY_PENSION,
        Regex("\\bCESSIONE\\b|\\bDELEGAZIONE\\b|\\bPRESTITO\\b") to PayslipCategory.LOAN_ASSIGNMENT,
        Regex("\\bSINDACAT|\\bQUOTA SINDACALE\\b") to PayslipCategory.UNION_FEE,
    )

    fun classify(code: String?, description: String): PayslipCategory {
        code?.let { ByCode[it.uppercase()] }?.let { return it }
        val text = description.uppercase()
        ByDescription.firstOrNull { it.first.containsMatchIn(text) }?.let { return it.second }
        return PayslipCategory.UNCLASSIFIED
    }
}
