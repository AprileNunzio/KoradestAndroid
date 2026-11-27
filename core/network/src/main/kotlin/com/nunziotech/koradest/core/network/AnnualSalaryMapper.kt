package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.AnnualSalary
import com.nunziotech.koradest.core.model.SalaryComponent
import com.nunziotech.koradest.core.model.SalaryComponentKey
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

internal object AnnualSalaryMapper {

    private val keyBindings: List<Pair<SalaryComponentKey, String>> = listOf(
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

    fun map(year: Int, roots: List<JsonElement>): AnnualSalary? {
        val objects = roots.flatMap(::flatten)
        val gross = objects.firstNotNullOfOrNull { it.cents("lordoTotale") } ?: return null
        val components = keyBindings.mapNotNull { (key, name) ->
            objects.firstNotNullOfOrNull { it.cents(name) }?.let { SalaryComponent(key, it) }
        }
        return AnnualSalary(
            year = year,
            grossCents = gross,
            netCents = objects.firstNotNullOfOrNull { it.cents("importNetto", "importoNetto") } ?: 0L,
            from = objects.firstNotNullOfOrNull { parseDate(it.text("dataDa")) },
            to = objects.firstNotNullOfOrNull { parseDate(it.text("dataA")) },
            components = components,
        )
    }

    private fun flatten(element: JsonElement, depth: Int = 0): List<JsonObject> = when {
        depth > MaxDepth -> emptyList()
        element is JsonObject -> listOf(element) + element.values.flatMap { flatten(it, depth + 1) }
        element is JsonArray -> element.flatMap { flatten(it, depth + 1) }
        else -> emptyList()
    }

    private const val MaxDepth = 6
}
