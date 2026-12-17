package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.util.UUID
import kotlin.math.abs

object BankCsvImporter {

    private val DateFormats = listOf(
        DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT),
        DateTimeFormatter.ofPattern("dd-MM-uuuu").withResolverStyle(ResolverStyle.STRICT),
        DateTimeFormatter.ISO_LOCAL_DATE,
        DateTimeFormatter.ofPattern("dd/MM/uu").withResolverStyle(ResolverStyle.STRICT),
    )

    private val ExpenseKeywords = listOf(
        BudgetCategory.GROCERIES to listOf("supermercato", "conad", "coop", "esselunga", "lidl", "eurospin", "carrefour", "md ", "pam ", "despar", "alimentari"),
        BudgetCategory.HEALTH to listOf("farmacia", "parafarmacia", "medic", "ospedale", "clinica", "dentist", "sanitar", "cup ", "ticket"),
        BudgetCategory.HOUSING_UTILITIES to listOf("enel", "eni ", "plenitude", "a2a", "hera", "acea", "iren", "luce", "gas", "acqua", "condomin"),
        BudgetCategory.PHONE_INTERNET to listOf("tim ", "vodafone", "wind", "iliad", "fastweb", "sky ", "fibra", "telefonia"),
        BudgetCategory.FUEL to listOf("eni station", "q8", "ip ", "tamoil", "esso", "carburant", "benzina", "diesel"),
        BudgetCategory.TRANSPORT to listOf("trenitalia", "italo", "atac", "atm ", "anm ", "autostrade", "telepass", "biglietto", "parcheggio"),
        BudgetCategory.EDUCATION to listOf("universit", "scuola", "mensa", "libreria", "tassa scolastica", "corso "),
        BudgetCategory.INSURANCE to listOf("assicurazion", "unipol", "generali", "allianz", "prima ", "rca "),
        BudgetCategory.SUBSCRIPTIONS to listOf("netflix", "spotify", "amazon prime", "disney", "dazn", "apple.com/bill", "google play"),
        BudgetCategory.EATING_OUT to listOf("ristorante", "pizzeria", "bar ", "caffetteria", "mcdonald", "deliveroo", "glovo", "just eat"),
    )

    private val IncomeKeywords = listOf(
        BudgetCategory.SALARY to listOf("stipendio", "noipa", "mef ", "ministero", "emolumenti", "retribuzione"),
        BudgetCategory.UNEMPLOYMENT to listOf("naspi", "disoccupazione", "inps"),
        BudgetCategory.CHILD_ALLOWANCE to listOf("assegno unico"),
        BudgetCategory.REFUND to listOf("rimborso", "storno", "cashback"),
    )

    fun parse(csv: String, existing: List<BudgetEntry> = emptyList()): List<BudgetEntry> {
        val lines = csv.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.size < 2) return emptyList()
        val delimiter = detectDelimiter(lines.first())
        val existingKeys = existing.map { dedupKey(it.date, it.signedAmountCents, it.description) }.toMutableSet()
        val results = mutableListOf<BudgetEntry>()

        for (rawLine in lines) {
            val cols = splitCsv(rawLine, delimiter)
            if (cols.size < 3) continue
            val dateIdx = cols.indexOfFirst { parseDate(it) != null }
            if (dateIdx < 0) continue
            val date = parseDate(cols[dateIdx]) ?: continue

            val amounts = cols.mapIndexedNotNull { idx, value ->
                if (idx == dateIdx) null else parseSignedCents(value)?.let { idx to it }
            }
            if (amounts.isEmpty()) continue
            val (amountIdx, signedCents) = amounts.last()
            if (signedCents == 0L) continue

            val description = cols
                .filterIndexed { idx, value -> idx != dateIdx && idx != amountIdx && parseDate(value) == null && parseSignedCents(value) == null }
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .joinToString(" · ")
                .ifBlank { "Movimento banca" }
                .take(120)

            val amount = abs(signedCents)
            val key = dedupKey(date, signedCents, description)
            if (!existingKeys.add(key)) continue

            val category = classify(description, signedCents > 0L)
            results.add(
                BudgetEntry(
                    id = "csv:${UUID.randomUUID()}",
                    date = date,
                    description = description,
                    amountCents = amount,
                    category = category,
                    recurring = false,
                    notes = if (category == BudgetCategory.HEALTH || category == BudgetCategory.EDUCATION) "#730" else "",
                    sourcePayslipId = null,
                ),
            )
        }
        return results.sortedByDescending { it.date }
    }

    private fun classify(description: String, income: Boolean): BudgetCategory {
        val lower = description.lowercase()
        val table = if (income) IncomeKeywords else ExpenseKeywords
        for ((category, words) in table) {
            if (words.any { it in lower }) return category
        }
        return if (income) BudgetCategory.EXTRA_INCOME else BudgetCategory.OTHER_EXPENSE
    }

    private fun detectDelimiter(header: String): Char {
        val semicolons = header.count { it == ';' }
        val commas = header.count { it == ',' }
        val tabs = header.count { it == '\t' }
        return when {
            semicolons >= commas && semicolons >= tabs && semicolons > 0 -> ';'
            tabs > commas -> '\t'
            else -> ','
        }
    }

    private fun splitCsv(line: String, delimiter: Char): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var quoted = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' -> {
                    if (quoted && i + 1 < line.length && line[i + 1] == '"') {
                        cur.append('"')
                        i++
                    } else {
                        quoted = !quoted
                    }
                }
                c == delimiter && !quoted -> {
                    out.add(cur.toString().trim())
                    cur.setLength(0)
                }
                else -> cur.append(c)
            }
            i++
        }
        out.add(cur.toString().trim())
        return out
    }

    private fun parseDate(raw: String): LocalDate? {
        val token = raw.trim().substringBefore(' ')
        if (token.length < 8) return null
        for (fmt in DateFormats) {
            try {
                return LocalDate.parse(token, fmt)
            } catch (_: DateTimeParseException) {
            }
        }
        return null
    }

    private fun parseSignedCents(raw: String): Long? {
        val cleaned = raw.trim()
            .replace("€", "")
            .replace("EUR", "", ignoreCase = true)
            .replace(" ", "")
        if (cleaned.isEmpty()) return null
        val sign = when {
            cleaned.startsWith("-") || cleaned.startsWith("−") -> -1L
            cleaned.startsWith("+") -> 1L
            else -> 1L
        }
        val unsigned = cleaned.trimStart('+', '-', '−')
        if (unsigned.isEmpty() || !unsigned.any { it.isDigit() }) return null
        val hasComma = ',' in unsigned
        val hasDot = '.' in unsigned
        val normalized = when {
            hasComma && hasDot -> {
                if (unsigned.lastIndexOf(',') > unsigned.lastIndexOf('.')) {
                    unsigned.replace(".", "").replace(',', '.')
                } else {
                    unsigned.replace(",", "")
                }
            }
            hasComma -> unsigned.replace(',', '.')
            else -> unsigned
        }
        if (!Regex("^\\d+(?:\\.\\d{1,2})?$").matches(normalized)) return null
        val euros = normalized.substringBefore('.').toLongOrNull() ?: return null
        val decPart = normalized.substringAfter('.', "").padEnd(2, '0').take(2).toLongOrNull() ?: return null
        return sign * (euros * 100L + decPart)
    }

    private val Whitespace = Regex("\\s+")

    private fun dedupKey(date: LocalDate, signedAmountCents: Long, description: String): String {
        val normalized = description.trim().lowercase().replace(Whitespace, " ")
        return "$date|$signedAmountCents|$normalized"
    }
}
