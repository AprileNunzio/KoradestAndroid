package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.ContributionFund
import com.nunziotech.koradest.core.model.ContributionPeriod
import com.nunziotech.koradest.core.model.PensionGender
import com.nunziotech.koradest.core.model.PensionProfile
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PensionSimulatorEngineTest {

    @Test
    fun overlappingPublicAndProfessionalPeriodsCountOnceForRightAndTriggerCumuloAdvice() {
        val today = LocalDate.of(2026, 12, 24)
        val report = PensionSimulatorEngine.simulate(
            birthDate = LocalDate.of(1985, 5, 10),
            profile = PensionProfile(
                gender = PensionGender.MALE,
                startedBefore1996 = false,
                extraPeriods = listOf(
                    ContributionPeriod(
                        id = "cassa_1",
                        startDate = LocalDate.of(2020, 1, 1),
                        endDate = LocalDate.of(2023, 12, 31),
                        fund = ContributionFund.CASSA_PROFESSIONALE,
                        weeks = 208,
                        annualGrossCents = 1_800_000L,
                        label = "Cassa Forense",
                    ),
                    ContributionPeriod(
                        id = "priv_1",
                        startDate = LocalDate.of(2015, 1, 1),
                        endDate = LocalDate.of(2019, 12, 31),
                        fund = ContributionFund.PRIVATO_FPLD,
                        weeks = 260,
                        annualGrossCents = 2_400_000L,
                        label = "Privato FPLD",
                    ),
                ),
            ),
            publicServices = listOf(
                PensionServiceInput(
                    startDate = LocalDate.of(2020, 9, 1),
                    endDate = LocalDate.of(2026, 8, 31),
                    annualGrossCents = 2_600_000L,
                ),
            ),
            currentAnnualGrossCents = 2_600_000L,
            currentMonthlyNetSalaryCents = 170_000L,
            isFixedTerm = false,
            childrenCount = 1,
            taxYear = 2026,
            today = today,
        )

        assertTrue(report.overlappingWeeks > 100)
        assertTrue(report.effectiveWeeksForRight < report.rawTotalWeeksAcrossFunds)
        assertEquals(3, report.distinctActiveFundsCount)
        assertNotNull(report.multiFundAdvice)
        assertTrue(report.multiFundAdvice!!.contains("Cumulo gratuito"))
        assertEquals(3, report.scenarios.size)
        assertTrue(report.baseScenario.estimatedMonthlyNetCents > 0L)
    }

    @Test
    fun parseInpsExtractTextDetectsFundsDatesAndWeeks() {
        val sampleText = """
            ISTITUTO NAZIONALE DELLA PREVIDENZA SOCIALE
            Estratto Conto Contributivo
            Gestione Lavoro Dipendente FPLD
            01/01/2017 31/12/2017 Lavoro dipendente 52 sett 22.400,00
            01/07/2018 31/08/2018 NASpI disoccupazione figurativa 9 sett 2.100,00
            Gestione Dipendenti Pubblici (ex INPDAP)
            01/09/2018 30/06/2019 Ministero Istruzione 43 sett 18.500,00
        """.trimIndent()

        val parsed = FiscalPdfParser.parseInpsExtractText(sampleText)
        assertEquals(3, parsed.periods.size)
        assertEquals(ContributionFund.PRIVATO_FPLD, parsed.periods[0].fund)
        assertEquals(52, parsed.periods[0].weeks)
        assertEquals(ContributionFund.FIGURATIVI_NASPI, parsed.periods[1].fund)
        assertEquals(9, parsed.periods[1].weeks)
        assertEquals(ContributionFund.PUBBLICO_INPDAP, parsed.periods[2].fund)
        assertEquals(43, parsed.periods[2].weeks)
    }
}
