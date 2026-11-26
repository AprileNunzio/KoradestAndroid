package com.nunziotech.koradest.module.profile

import java.time.LocalDate

object FiscalCode {
    private val Shape = Regex("^[A-Z]{6}[0-9LMNPQRSTUV]{2}[ABCDEHLMPRST][0-9LMNPQRSTUV]{2}[A-Z][0-9LMNPQRSTUV]{3}[A-Z]$")
    private val OddValues = intArrayOf(1, 0, 5, 7, 9, 13, 15, 17, 19, 21, 2, 4, 18, 20, 11, 3, 6, 8, 12, 14, 16, 10, 22, 25, 24, 23)
    private const val MonthLetters = "ABCDEHLMPRST"
    private const val OmocodiaDigits = "LMNPQRSTUV"

    fun normalize(raw: String): String = raw.filterNot(Char::isWhitespace).uppercase()

    fun isValid(raw: String): Boolean {
        val code = normalize(raw)
        return Shape.matches(code) && checkChar(code.substring(0, 15)) == code[15]
    }

    fun birthDateAndSex(raw: String, referenceYear: Int): Pair<LocalDate, Sex>? {
        val code = normalize(raw)
        if (!isValid(code)) return null
        val year2 = decodeDigits(code.substring(6, 8)) ?: return null
        val month = MonthLetters.indexOf(code[8]) + 1
        val dayRaw = decodeDigits(code.substring(9, 11)) ?: return null
        val sex = if (dayRaw > 40) Sex.FEMALE else Sex.MALE
        val day = if (dayRaw > 40) dayRaw - 40 else dayRaw
        val century = referenceYear - referenceYear % 100
        val year = (century + year2).let { if (it > referenceYear) it - 100 else it }
        val date = runCatching { LocalDate.of(year, month, day) }.getOrNull() ?: return null
        return date to sex
    }

    fun matches(identity: Identity, referenceYear: Int): Boolean {
        val decoded = birthDateAndSex(identity.fiscalCode, referenceYear) ?: return false
        val dateOk = identity.birthDate == null || identity.birthDate == decoded.first
        val sexOk = identity.sex == null || identity.sex == decoded.second
        return dateOk && sexOk
    }

    private fun decodeDigits(part: String): Int? {
        val digits = part.map { c ->
            when {
                c.isDigit() -> c.digitToInt()
                else -> OmocodiaDigits.indexOf(c).takeIf { it >= 0 } ?: return null
            }
        }
        return digits.fold(0) { acc, d -> acc * 10 + d }
    }

    private fun checkChar(first15: String): Char {
        var sum = 0
        first15.forEachIndexed { index, c ->
            val value = if (c.isDigit()) c.digitToInt() else c - 'A'
            sum += if (index % 2 == 0) OddValues[value] else value
        }
        return 'A' + sum % 26
    }
}
