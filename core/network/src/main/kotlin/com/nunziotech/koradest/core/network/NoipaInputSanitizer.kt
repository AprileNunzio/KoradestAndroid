package com.nunziotech.koradest.core.network

internal object NoipaInputSanitizer {

    private val TaxCodePattern = Regex("^[A-Z0-9]{16}$")
    private val PeriodKeyPattern = Regex("^\\d{6}$")
    private val SafeIdPattern = Regex("^[A-Za-z0-9_.:/-]{1,128}$")
    private val SafeRefPattern = Regex("^[A-Za-z0-9_./-]{1,64}$")
    private val MultiSpace = Regex("\\s{2,}")
    private val YearRange = 1990..2100

    fun isValidTaxCode(value: String): Boolean = TaxCodePattern.matches(value)

    fun isValidYear(year: Int): Boolean = year in YearRange

    fun isValidPeriodKey(value: String): Boolean {
        if (!PeriodKeyPattern.matches(value)) return false
        val year = value.substring(0, 4).toIntOrNull() ?: return false
        val month = value.substring(4, 6).toIntOrNull() ?: return false
        return year in YearRange && month in 1..12
    }

    fun isValidRemoteId(value: String): Boolean =
        SafeIdPattern.matches(value) && !value.contains("..")

    fun isValidRefToken(value: String): Boolean =
        SafeRefPattern.matches(value) && !value.contains("..")

    fun sanitizeText(value: String?, maxLength: Int = 400): String =
        value.orEmpty()
            .replace(MultiSpace, " ")
            .trim()
            .take(maxLength)
}
