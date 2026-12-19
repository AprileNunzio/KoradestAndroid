package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.CurrentService
import com.nunziotech.koradest.core.model.EsperoCompartment
import com.nunziotech.koradest.core.model.EsperoProfile
import com.nunziotech.koradest.core.model.ExtraCuRecord
import com.nunziotech.koradest.core.model.ExtraCuSource
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.Filed730Record
import com.nunziotech.koradest.core.model.FiscalDossier
import com.nunziotech.koradest.core.model.IseeProfile
import com.nunziotech.koradest.core.model.Lease
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.RentContractType
import com.nunziotech.koradest.core.model.SchoolProfile
import com.nunziotech.koradest.core.model.StaffCategory
import com.nunziotech.koradest.core.model.TaxCertificate
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FiscalAdvisorEngineTest {

    private val today = LocalDate.of(2026, 6, 15)

    @Test
    fun irpefBracketsRespect2025Vs2026Rates() {
        // €35.000: 28k * 23% (6440) + 7k * 35% (2450) = €8.890 in 2025
        assertEquals(889_000L, FiscalRules.grossIrpefCents(3_500_000L, 2025))
        // €35.000: 28k * 23% (6440) + 7k * 33% (2310) = €8.750 in 2026
        assertEquals(875_000L, FiscalRules.grossIrpefCents(3_500_000L, 2026))
    }

    @Test
    fun certificateWithoutReadAmountsFallsBackToPayslips() {
        val emptyCu = TaxCertificate("cu-2025", 2025, 2026, 0L, 0L, 0L, 0L, 0L, 0L, 0L)
        val payslips = (1..12).map { month ->
            Payslip(
                id = "p$month",
                indexName = "i$month",
                referenceMonth = YearMonth.of(2025, month),
                netCents = 150_000L,
                grossCents = 200_000L,
                deductionsCents = 50_000L,
                issueType = "Ordinaria",
                administration = "MIM",
                producedOn = null,
                payableOn = null,
                earnings = emptyList(),
                deductions = emptyList(),
                pdfStored = false,
            )
        }

        val report = FiscalAdvisorEngine.analyze(
            payslips = payslips,
            certificates = listOf(emptyCu),
            annualSalaries = emptyList(),
            budgetEntries = emptyList(),
            plan = FamilyPlan(),
            absences = emptyList(),
            person = FiscalPersonContext(),
            today = today,
            requestedYear = 2025,
        )

        assertEquals(2_400_000L * 9_085L / 10_000L, report.yearlyHistory.first { it.taxYear == 2025 }.totalIncomeCents)
    }

    @Test
    fun detectsMultiCuConguaglioDebtRiskWithNoipaAndNaspi() {
        val noipaCu = TaxCertificate(
            id = "cu-2025",
            taxYear = 2025,
            certificationYear = 2026,
            employmentIncomeCents = 2_200_000L, // €22.000
            irpefWithheldCents = 280_000L, // €2.800
            regionalSurtaxCents = 30_000L,
            municipalSurtaxCents = 15_000L,
            municipalAdvanceCents = 0L,
            integrativeTreatmentCents = 120_000L, // €1.200 received!
            severanceCents = 0L,
        )
        val naspiCu = ExtraCuRecord(
            id = "naspi-2025",
            taxYear = 2025,
            issuerName = "INPS - NASpI",
            sourceType = ExtraCuSource.INPS_NASPI,
            employmentIncomeCents = 900_000L, // €9.000 -> total €31.000 (> €28k!)
            irpefWithheldCents = 60_000L, // €600
        )
        val plan = FamilyPlan(
            fiscalDossier = FiscalDossier(extraCus = listOf(naspiCu)),
        )

        val report = FiscalAdvisorEngine.analyze(
            payslips = emptyList(),
            certificates = listOf(noipaCu),
            annualSalaries = emptyList(),
            budgetEntries = emptyList(),
            plan = plan,
            absences = emptyList(),
            person = FiscalPersonContext(),
            today = today,
            requestedYear = 2025,
        )

        assertEquals(AdvisorVerdict.DEBT_RISK, report.verdict)
        assertTrue(report.debtsAndRisks.any { it.id == "risk_multi_cu" })
        assertTrue(report.debtsAndRisks.any { it.id == "risk_integrative_clawback" })
        val snap2025 = report.yearlyHistory.first { it.taxYear == 2025 }
        assertEquals(2, snap2025.cuCount)
        assertEquals(3_100_000L, snap2025.totalIncomeCents)
    }

    @Test
    fun calculatesMedicalExpensesRentCartaDocenteAndMultiYearHistory() {
        val cu2025 = TaxCertificate(
            id = "cu-2025",
            taxYear = 2025,
            certificationYear = 2026,
            employmentIncomeCents = 2_400_000L,
            irpefWithheldCents = 420_000L,
            regionalSurtaxCents = 30_000L,
            municipalSurtaxCents = 10_000L,
            municipalAdvanceCents = 0L,
            integrativeTreatmentCents = 0L,
            severanceCents = 160_000L,
        )
        val entries = listOf(
            BudgetEntry(
                id = "m1",
                date = LocalDate.of(2025, 4, 10),
                description = "Farmacia medicinali",
                amountCents = 52_911L, // €529,11 -> €400 over franchise -> €76 recovery
                category = BudgetCategory.HEALTH,
                recurring = false,
                notes = "",
                sourcePayslipId = null,
            ),
            BudgetEntry(
                id = "m2",
                date = LocalDate.of(2025, 5, 10),
                description = "Visita oculistica privata",
                amountCents = 15_000L,
                category = BudgetCategory.HEALTH,
                recurring = false,
                notes = "#contanti", // excluded for traceability!
                sourcePayslipId = null,
            ),
        )
        val plan = FamilyPlan(
            leases = listOf(
                Lease(
                    id = "l1",
                    name = "Affitto casa",
                    rentCents = 65_000L,
                    chargesCents = 5_000L,
                    nextDue = LocalDate.of(2025, 5, 5),
                ),
            ),
            fiscalDossier = FiscalDossier(
                isee = IseeProfile(valueCents = 1_600_000L, year = 2026, expiresOn = LocalDate.of(2026, 12, 31)),
                rentType = RentContractType.AGREED_CANON,
                filed730s = listOf(
                    Filed730Record(taxYear = 2024, totalIncomeCents = 2_300_000L, totalDeductionsCents = 50_000L, outcomeCents = 65_000L),
                ),
            ),
        )
        val person = FiscalPersonContext(
            birthDate = LocalDate.of(1990, 3, 10),
            schoolProfile = SchoolProfile(
                schoolName = "Liceo Scientifico",
                mechanographicCode = "RMPS000001",
                city = "Roma",
                province = "RM",
                staffCategory = StaffCategory.TEACHER,
                role = "Docente",
                contractType = ContractType.PERMANENT,
                serviceStart = LocalDate.of(2021, 9, 1),
                contractEnd = null,
                weeklyHours = 18,
                campus = "",
                serviceProtocol = "",
                notes = "",
            ),
            currentService = CurrentService(
                schoolName = "Liceo Scientifico",
                schoolCode = "RMPS000001",
                start = LocalDate.of(2021, 9, 1),
                end = LocalDate.of(2026, 8, 31),
                contract = ContractType.PERMANENT,
                daysThisYear = 180,
                staffCategory = StaffCategory.TEACHER,
            ),
        )

        val report = FiscalAdvisorEngine.analyze(
            payslips = emptyList(),
            certificates = listOf(cu2025),
            annualSalaries = emptyList(),
            budgetEntries = entries,
            plan = plan,
            absences = emptyList(),
            person = person,
            today = today,
            requestedYear = 2025,
        )

        assertEquals(52_911L, report.medicalSpentCents)
        assertEquals(0L, report.medicalFranchiseRemainingCents)
        assertTrue(report.deductionLines.any { it.id == "ded_medical" && it.estimatedRecoveryCents == 7_600L })
        assertTrue(report.deductionLines.any { it.id == "ded_rent" && it.estimatedRecoveryCents == 24_790L })
        assertTrue(report.creditsOwedToUser.any { it.id == "credit_carta_docente" })
        assertTrue(report.debtsAndRisks.any { it.id == "risk_cash_untraceable" })
        assertTrue(report.reliefsAndBenefits.any { it.id == "relief_isee_active" })
        assertTrue(report.yearlyHistory.any { it.taxYear == 2024 && it.filed730?.outcomeCents == 65_000L })
    }

    @Test
    fun fondoEsperoSimulatorShowsNetAdvantageAndSilentConsentAlert() {
        val sim = FondoEsperoSimulator.simulate(
            annualGrossCents = 2_600_000L,
            payslipEsperoAnnualCents = 0L,
            profile = EsperoProfile(
                enrolled = false,
                employeePercentBps = 100,
                compartment = EsperoCompartment.CRESCITA,
                hiredAfter2019 = true,
                yearsToRetirement = 25,
            ),
            taxYear = 2026,
        )

        assertEquals(26_000L, sim.annualEmployerFreeMatchCents)
        assertTrue(sim.monthlyEmployerFreeMatchCents > 0L)
        assertTrue(sim.monthlyEmployeeContributionCents > 0L)
        assertTrue(sim.netAdvantageCents > 0L)
        assertTrue(sim.esperoExitTaxPercent < sim.tfrExitTaxPercent.toDouble())
        assertTrue(sim.silentConsentAlert)
        assertEquals(EsperoVerdict.HIGHLY_RECOMMENDED, sim.verdict)
        assertTrue(sim.comparisonRows.size >= 5)
        assertTrue(sim.faqs.size >= 4)
        assertTrue(sim.pros.isNotEmpty() && sim.cons.isNotEmpty())

        val shortHorizon = FondoEsperoSimulator.simulate(
            annualGrossCents = 2_600_000L,
            payslipEsperoAnnualCents = 0L,
            profile = EsperoProfile(yearsToRetirement = 4),
            taxYear = 2026,
        )
        assertEquals(EsperoVerdict.EVALUATE_CAREFULLY, shortHorizon.verdict)

        val mediumHorizon = FondoEsperoSimulator.simulate(
            annualGrossCents = 2_600_000L,
            payslipEsperoAnnualCents = 0L,
            profile = EsperoProfile(yearsToRetirement = 8),
            taxYear = 2026,
        )
        assertEquals(EsperoVerdict.RECOMMENDED_PRUDENT, mediumHorizon.verdict)
    }

    @Test
    fun pdfParserExtractsInpsCuAnd730FieldsOffline() {
        val cuText = """
            CERTIFICAZIONE UNICA 2026
            INPS - Istituto Nazionale della Previdenza Sociale (NASpI)
            Redditi di lavoro dipendente 8.450,50
            Ritenute IRPEF 1.120,00
            Trattamento integrativo erogato 350,00
        """.trimIndent()
        val parsedCu = FiscalPdfParser.parseExtraCuText(cuText)
        assertEquals(2025, parsedCu.taxYear)
        assertEquals(ExtraCuSource.INPS_NASPI, parsedCu.sourceType)
        assertEquals(845_050L, parsedCu.employmentIncomeCents)
        assertEquals(112_000L, parsedCu.irpefWithheldCents)
        assertEquals(35_000L, parsedCu.integrativeTreatmentCents)

        val text730 = """
            MODELLO 730/2025
            Reddito complessivo 26.500,00
            Totale detrazioni 980,00
            Importo che sarà rimborsato 640,25
        """.trimIndent()
        val parsed730 = FiscalPdfParser.parse730Text(text730)
        assertEquals(2024, parsed730.taxYear)
        assertEquals(2_650_000L, parsed730.totalIncomeCents)
        assertEquals(98_000L, parsed730.totalDeductionsCents)
        assertEquals(64_025L, parsed730.outcomeCents)
    }

    @Test
    fun aranPayTableAuditorAndWhatIfSimulatorWorkAccurately() {
        val audit = AranPayTableAuditor.audit(
            payslips = emptyList(),
            roleGroup = AranRoleGroup.DOCENTE_SECONDARIA_II,
            stepYears = 9,
        )
        assertEquals(AranAuditStatus.INSUFFICIENT_DATA, audit.status)
        assertEquals(15, audit.nextStepYears)
        assertTrue(audit.nextStepMonthlyGrossGainCents > 0L)

        val extraTask = FiscalWhatIfSimulator.simulateExtraTask(
            grossExtraCents = 200_000L, // €2.000 PNRR
            currentAnnualTaxableIncomeCents = 2_750_000L, // €27.500 -> crosses €28k!
            taxYear = 2026,
        )
        assertTrue(extraTask.netInPocketCents in 100_000L..160_000L)
        assertTrue(extraTask.crossesBracketWarning)

        val esperoTopUp = FiscalWhatIfSimulator.simulateEsperoTopUp(
            extraVoluntaryCents = 100_000L, // €1.000
            alreadyContributedCents = 50_000L,
            currentAnnualTaxableIncomeCents = 3_000_000L, // 33% in 2026
            taxYear = 2026,
        )
        assertEquals(33_000L, esperoTopUp.irpefSavingCents)
        assertEquals(67_000L, esperoTopUp.realNetCostCents)
    }

    @Test
    fun deadlinesAndIseeChecklistAdaptToUserProfile() {
        val person = FiscalPersonContext(
            birthDate = LocalDate.of(1992, 5, 1),
            dependents = listOf(
                AdvisorDependent(LocalDate.of(2021, 3, 1), isSpouse = false, isChild = true, taxDependent = true, hasLaw104 = false),
            ),
            schoolProfile = SchoolProfile(
                schoolName = "IC Roma",
                mechanographicCode = "RMIC000001",
                city = "Roma",
                province = "RM",
                staffCategory = StaffCategory.TEACHER,
                role = "Docente",
                contractType = ContractType.FIXED_TERM_UNTIL_30_JUNE,
                serviceStart = LocalDate.of(2025, 9, 1),
                contractEnd = LocalDate.of(2026, 6, 30),
                weeklyHours = 18,
                campus = "",
                serviceProtocol = "",
                notes = "",
            ),
        )
        val deadlines = FiscalDeadlinesAndIsee.upcomingDeadlines(
            today = LocalDate.of(2026, 2, 10),
            person = person,
            plan = FamilyPlan(),
            hasMultiCu = true,
        )
        assertTrue(deadlines.any { it.id == "dl_isee_feb28" })
        assertTrue(deadlines.any { it.id == "dl_naspi_68d" })
        assertTrue(deadlines.any { it.id == "dl_carta_docente_aug31" })
        assertTrue(deadlines.any { it.id == "dl_acconto_nov30" })

        val checklist = FiscalDeadlinesAndIsee.buildIseeChecklist(FamilyPlan(), person, emptyList())
        assertEquals(5, checklist.items.size)
    }
}
