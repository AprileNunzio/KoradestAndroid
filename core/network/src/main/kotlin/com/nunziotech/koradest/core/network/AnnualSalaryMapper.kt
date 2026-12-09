package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.AnnualSalary
import com.nunziotech.koradest.core.model.AnnualWithholdingEntry
import com.nunziotech.koradest.core.model.MonthlyGrossPoint
import com.nunziotech.koradest.core.model.SalaryComponent
import com.nunziotech.koradest.core.model.SalaryComponentKey
import java.time.YearMonth
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

internal object AnnualSalaryMapper {

    private val summaryBindings: List<Pair<SalaryComponentKey, String>> = listOf(
        SalaryComponentKey.QUALIFICATION to "lordoQualificaIis",
        SalaryComponentKey.OTHER_ALLOWANCES to "lordoAltreIndennita",
        SalaryComponentKey.OVERTIME to "lordoStraordinario",
        SalaryComponentKey.OTHER_ACCESSORY to "lordoAltreAccessorie",
        SalaryComponentKey.ARREARS_CREDIT to "totalearretratiACredito",
        SalaryComponentKey.OTHER_ADJUSTMENTS_CREDIT to "totaleAltriConguagliCompetenze",
        SalaryComponentKey.FAMILY_ALLOWANCE to "totaleAnf",
        SalaryComponentKey.TAX_RELIEF to "totaleImportoDetrazioni",
        SalaryComponentKey.SOCIAL_SECURITY to "totaleRitenutePrevidenziali",
        SalaryComponentKey.TAX to "totaleRitenuteFiscali",
        SalaryComponentKey.SURTAXES to "totaleAddiizionali",
        SalaryComponentKey.LOANS to "totaleRitenutePerPrestiti",
        SalaryComponentKey.INSURANCE to "totaleRitenutePerAssicurazioni",
        SalaryComponentKey.MANDATORY_RECOVERIES to "totaleRecuperiObbligatori",
        SalaryComponentKey.ARREARS_DEBIT to "totaleArretratiAdebit",
        SalaryComponentKey.OTHER_WITHHOLDINGS to "totaleAltreRitenute",
        SalaryComponentKey.OTHER_ADJUSTMENTS_DEBIT to "totaleAltriConguagliRitenute",
    )

    private val breakdownBindings: Map<String, SalaryComponentKey> = mapOf(
        "competenze contrattuali" to SalaryComponentKey.QUALIFICATION,
        "competenze altro" to SalaryComponentKey.OTHER_ALLOWANCES,
        "competenze accessorie" to SalaryComponentKey.OTHER_ACCESSORY,
        "ritenute previdenziali" to SalaryComponentKey.SOCIAL_SECURITY,
        "ritenute fiscali" to SalaryComponentKey.TAX,
        "ritenute di categoria" to SalaryComponentKey.OTHER_WITHHOLDINGS,
    )

    private val MonthYear = Regex("^(\\d{2})/(\\d{4})$")

    fun summary(payload: JsonElement): AnnualSalary? {
        val root = payload as? JsonObject ?: return null
        val to = month(root.text("dataA")) ?: return null
        val entries = root.array("datiEconomici").orEmpty().mapNotNull { it.asObject }
        if (entries.none { it.cents("lordoTotale") != null }) return null
        val components = summaryBindings.mapNotNull { (key, name) ->
            val values = entries.mapNotNull { it.cents(name) }
            if (values.isEmpty()) null else SalaryComponent(key, values.sum())
        }
        return AnnualSalary(
            year = to.year,
            grossCents = entries.sumOf { it.cents("lordoTotale") ?: 0L },
            netCents = entries.sumOf { it.cents("importNetto") ?: 0L },
            from = month(root.text("dataDa"))?.atDay(1),
            to = to.atEndOfMonth(),
            components = components,
        )
    }

    fun breakdowns(payload: JsonElement): List<AnnualSalary> =
        (payload as? JsonArray).orEmpty().mapNotNull { element -> element.asObject?.let(::breakdown) }

    fun monthlyTrends(payload: JsonElement): Map<Int, List<MonthlyGrossPoint>> {
        val result = LinkedHashMap<Int, List<MonthlyGrossPoint>>()
        (payload as? JsonArray).orEmpty().forEach { element ->
            val entry = element.asObject ?: return@forEach
            val year = entry.text("riferimento")?.toIntOrNull()?.takeIf(NoipaInputSanitizer::isValidYear)
                ?: return@forEach
            val points = entry.array("chartInfo").orEmpty().mapNotNull { item ->
                val obj = item.asObject ?: return@mapNotNull null
                val label = NoipaInputSanitizer.sanitizeText(obj.text("riferimento"), 40)
                val gross = obj.cents("retribuzioneLorda") ?: return@mapNotNull null
                if (label.isEmpty()) null else MonthlyGrossPoint(label, gross)
            }
            if (points.isNotEmpty()) result[year] = points
        }
        return result
    }

    fun mergeTrends(
        salaries: List<AnnualSalary>,
        trends: Map<Int, List<MonthlyGrossPoint>>,
    ): List<AnnualSalary> {
        if (trends.isEmpty()) return salaries
        val enriched = salaries.map { salary ->
            val points = trends[salary.year].orEmpty()
            if (points.isEmpty()) salary else salary.copy(monthlyTrend = points)
        }
        val existingYears = enriched.map { it.year }.toSet()
        val extra = trends.entries
            .filterNot { it.key in existingYears }
            .map { (year, points) ->
                val totalGross = points.sumOf { it.grossCents }
                AnnualSalary(
                    year = year,
                    grossCents = totalGross,
                    netCents = 0L,
                    from = null,
                    to = null,
                    components = emptyList(),
                    monthlyTrend = points,
                )
            }
        return (enriched + extra).sortedByDescending { it.year }
    }

    fun withholdingDistribution(payload: JsonElement): Map<Int, List<AnnualWithholdingEntry>> {
        val result = LinkedHashMap<Int, List<AnnualWithholdingEntry>>()
        val rows = when (payload) {
            is JsonArray -> payload
            is JsonObject -> payload.array("ripartizioneAnnua", "list", "lista", "ritenute") ?: return emptyMap()
            else -> return emptyMap()
        }
        rows.forEach { element ->
            val obj = element.asObject ?: return@forEach
            val year = obj.int("anno", "year", "riferimento", "annoFiscale")
                ?.takeIf(NoipaInputSanitizer::isValidYear)
                ?: return@forEach
            val nested = obj.array("ripartizioneImporti", "chartInfo", "listaRitenute", "ritenute", "dettaglio")
            val entries = if (nested != null) {
                nested.mapNotNull { item -> item.asObject?.let(::withholdingEntry) }
            } else {
                listOfNotNull(withholdingEntry(obj))
            }
            if (entries.isNotEmpty()) {
                result[year] = (result[year].orEmpty() + entries).distinct()
            }
        }
        return result
    }

    fun mergeWithholdingDistribution(
        salaries: List<AnnualSalary>,
        distribution: Map<Int, List<AnnualWithholdingEntry>>,
    ): List<AnnualSalary> {
        if (distribution.isEmpty()) return salaries
        return salaries.map { salary ->
            val entries = distribution[salary.year].orEmpty()
            if (entries.isEmpty()) salary else salary.copy(withholdingDistribution = entries)
        }
    }

    private fun withholdingEntry(item: JsonObject): AnnualWithholdingEntry? {
        val amount = item.cents("importo", "valore", "totale", "ritenuta", "amount") ?: return null
        if (amount == 0L) return null
        val code = NoipaInputSanitizer.sanitizeText(
            item.text("codRitenuta", "codiceRitenuta", "codeWithholding", "codice"),
            40,
        )
        val label = NoipaInputSanitizer.sanitizeText(
            item.text("descrizione", "withholdingTax", "descrizioneRitenuta", "ritenuta", "voce", "label"),
            160,
        ).ifBlank { code }
        if (label.isBlank()) return null
        return AnnualWithholdingEntry(code = code, label = label, amountCents = amount)
    }

    private fun breakdown(entry: JsonObject): AnnualSalary? {
        val year = entry.int("anno") ?: return null
        val components = entry.array("chartInfo").orEmpty().mapNotNull { element ->
            val item = element.asObject ?: return@mapNotNull null
            val key = breakdownBindings[item.text("ripartizioneLorda")?.lowercase()] ?: return@mapNotNull null
            item.cents("valore")?.let { SalaryComponent(key, it) }
        }
        if (components.none { it.key.isEarning }) return null
        val gross = components.filter { it.key.isEarning }.sumOf { it.amountCents }
        val withheld = components.filterNot { it.key.isEarning }.sumOf { it.amountCents }
        return AnnualSalary(
            year = year,
            grossCents = gross,
            netCents = gross - withheld,
            from = null,
            to = null,
            components = components,
        )
    }

    private fun month(raw: String?): YearMonth? {
        val match = MonthYear.matchEntire(raw.orEmpty()) ?: return null
        val value = match.groupValues[1].toInt()
        return if (value in 1..12) YearMonth.of(match.groupValues[2].toInt(), value) else null
    }
}
