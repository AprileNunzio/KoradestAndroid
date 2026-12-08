package com.nunziotech.koradest.module.scoring.decrees

import com.nunziotech.koradest.module.scoring.CareerApplication
import com.nunziotech.koradest.module.scoring.RankingType
import java.time.LocalDate

/**
 * Registro centralizzato delle tabelle di valutazione per Decreto Ministeriale.
 * Per supportare futuri bandi (es. D.M. 2027/2030) è sufficiente registrare qui una nuova tabella.
 */
object DecreeRegistry {

    private val tables: Map<DecreeId, MinisterialDecreeTable> = mapOf(
        DecreeId.DM_716_2014 to Dm716_2014Table.table,
        DecreeId.DM_640_2017 to Dm640_2017Table.table,
        DecreeId.DM_50_2021 to Dm50_2021Table.table,
        DecreeId.DM_89_2024 to Dm89_2024Table.table,
        DecreeId.OM_21_2009_24M to Om21_2009PermanentTable.table,
    )

    fun table(id: DecreeId): MinisterialDecreeTable =
        tables[id] ?: Dm89_2024Table.table

    fun latestThirdBand(): MinisterialDecreeTable = table(DecreeId.LatestThirdBand)

    fun thirdBandTables(): List<MinisterialDecreeTable> =
        DecreeId.ThirdBandOrdered.map(::table)

    /**
     * Deduce il Decreto Ministeriale di riferimento da una domanda inserita dall'utente,
     * usando prima il campo esplicito [CareerApplication.decreeId], poi l'etichetta di triennio
     * e infine la data di invio.
     */
    fun resolveForApplication(application: CareerApplication): DecreeId {
        application.decreeId?.let { return it }
        if (application.rankingType == RankingType.PERMANENT_24_MONTHS) {
            return DecreeId.OM_21_2009_24M
        }
        val yearFromPeriod = extractFirstYear(application.periodLabel)
        val year = yearFromPeriod ?: application.submittedOn?.year
        return if (year != null) {
            inferThirdBandDecreeByYear(year)
        } else {
            DecreeId.LatestThirdBand
        }
    }

    fun inferThirdBandDecreeByYear(year: Int): DecreeId = when {
        year <= 2016 -> DecreeId.DM_716_2014
        year <= 2020 -> DecreeId.DM_640_2017
        year <= 2023 -> DecreeId.DM_50_2021
        else -> DecreeId.DM_89_2024
    }

    fun inferThirdBandDecreeByDate(date: LocalDate): DecreeId =
        inferThirdBandDecreeByYear(date.year)

    private fun extractFirstYear(periodLabel: String): Int? =
        YearRegex.find(periodLabel)?.value?.toIntOrNull()

    private val YearRegex = Regex("(19|20)\\d{2}")
}
