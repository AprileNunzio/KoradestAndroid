package com.nunziotech.koradest.screenshots

import com.nunziotech.koradest.core.domain.calc.CoupleSettlementEngine
import com.nunziotech.koradest.core.domain.calc.CreditSchedule
import com.nunziotech.koradest.core.domain.calc.Debts
import com.nunziotech.koradest.core.domain.calc.FamilyBudget
import com.nunziotech.koradest.core.domain.calc.LeaveAndNaspiCalculator
import com.nunziotech.koradest.core.domain.calc.NetWorthCalculator
import com.nunziotech.koradest.core.domain.calc.SickLeaveCalculator
import com.nunziotech.koradest.core.domain.calc.SpendingStatisticsCalculator
import com.nunziotech.koradest.core.domain.calc.Tax730Calculator
import com.nunziotech.koradest.core.domain.calc.Wallet
import com.nunziotech.koradest.core.domain.repository.DiscoveredLanPeer
import com.nunziotech.koradest.core.domain.repository.HouseholdSyncState
import com.nunziotech.koradest.core.domain.repository.SessionState
import com.nunziotech.koradest.core.domain.usecase.Dashboard
import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.AbsenceCategory
import com.nunziotech.koradest.core.model.Account
import com.nunziotech.koradest.core.model.AccountKind
import com.nunziotech.koradest.core.model.AssetKind
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.CurrentService
import com.nunziotech.koradest.core.model.EntryAttribution
import com.nunziotech.koradest.core.model.FamilyAsset
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.Frequency
import com.nunziotech.koradest.core.model.HouseholdConfig
import com.nunziotech.koradest.core.model.HouseholdMember
import com.nunziotech.koradest.core.model.HouseholdMode
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaProfile
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.PlannedItem
import com.nunziotech.koradest.core.model.SavingsGoal
import com.nunziotech.koradest.core.model.SavingsGoalCategory
import com.nunziotech.koradest.core.model.SchoolPayrollRow
import com.nunziotech.koradest.core.model.SchoolPayrollSection
import com.nunziotech.koradest.core.model.SplitRule
import com.nunziotech.koradest.core.model.SyncConflict
import com.nunziotech.koradest.core.model.TrustedPeer
import com.nunziotech.koradest.feature.assenze.AbsencesUiState
import com.nunziotech.koradest.feature.bilancio.BudgetTab
import com.nunziotech.koradest.feature.bilancio.BudgetUiState
import com.nunziotech.koradest.feature.home.HomeUiState
import com.nunziotech.koradest.feature.noipa.NoipaDerivedData
import com.nunziotech.koradest.feature.noipa.NoipaSection
import com.nunziotech.koradest.feature.noipa.NoipaTab
import com.nunziotech.koradest.feature.noipa.NoipaUiState
import com.nunziotech.koradest.feature.servizi.career.CareerTab
import com.nunziotech.koradest.feature.servizi.career.CareerUiState
import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.SchoolSector
import com.nunziotech.koradest.module.scoring.ScoringProfile
import com.nunziotech.koradest.module.scoring.ServiceKind
import com.nunziotech.koradest.module.scoring.ServicePeriod
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import kotlinx.collections.immutable.toImmutableList

internal object DemoScreenshotFixtures {

    val today: LocalDate = LocalDate.of(2026, 11, 18)
    private val month: YearMonth = YearMonth.from(today)

    private val memberA = HouseholdMember(
        id = "m-mario",
        name = "Mario",
        accentIndex = 0,
        monthlyIncomeCents = 168_000L,
        isLocalOwner = true,
    )
    private val memberB = HouseholdMember(
        id = "m-elena",
        name = "Elena",
        accentIndex = 1,
        monthlyIncomeCents = 142_000L,
        isLocalOwner = false,
    )

    private val entries: List<BudgetEntry> = listOf(
        BudgetEntry("e1", LocalDate.of(2026, 11, 2), "Stipendio Scuola", 168_000L, BudgetCategory.SALARY, true, "", null),
        BudgetEntry("e2", LocalDate.of(2026, 11, 3), "Stipendio Elena", 142_000L, BudgetCategory.SALARY, true, "", null),
        BudgetEntry("e3", LocalDate.of(2026, 11, 5), "Affitto casa", 75_000L, BudgetCategory.RENT_MORTGAGE, true, "", null),
        BudgetEntry("e4", LocalDate.of(2026, 11, 8), "Spesa supermercato", 18_450L, BudgetCategory.GROCERIES, false, "", null),
        BudgetEntry("e5", LocalDate.of(2026, 11, 11), "Bolletta luce e gas", 13_900L, BudgetCategory.HOUSING_UTILITIES, true, "", null),
        BudgetEntry("e6", LocalDate.of(2026, 11, 14), "Visita dentistica #730", 12_000L, BudgetCategory.HEALTH, false, "#730", null),
        BudgetEntry("e7", LocalDate.of(2026, 11, 16), "Carburante auto", 6_500L, BudgetCategory.TRANSPORT, false, "", null),
    )

    private val plan: FamilyPlan = FamilyPlan(
        accounts = listOf(
            Account("acc-1", "Conto Famiglia", AccountKind.CHECKING, 425_000L, today.minusMonths(6), receivesNoipa = true, includeInMonthlyBudget = true),
            Account("acc-2", "Libretto Risparmio", AccountKind.SAVINGS, 680_000L, today.minusMonths(6), receivesNoipa = false, includeInMonthlyBudget = false),
        ),
        items = listOf(
            PlannedItem("p1", "Internet Fibra", 2_990L, BudgetCategory.PHONE_INTERNET, Frequency.MONTHLY, LocalDate.of(2026, 11, 25), 0, "acc-1"),
            PlannedItem("p2", "Assicurazione Auto", 38_000L, BudgetCategory.TRANSPORT, Frequency.SEMIANNUAL, LocalDate.of(2026, 12, 10), 0, "acc-1"),
        ),
        savingsGoals = listOf(
            SavingsGoal("g1", "Vacanze Estate 2027", SavingsGoalCategory.VACATION, 250_000L, 145_000L, LocalDate.of(2027, 7, 1), false),
            SavingsGoal("g2", "Fondo Emergenza", SavingsGoalCategory.EMERGENCY_FUND, 600_000L, 480_000L, LocalDate.of(2027, 12, 1), false),
            SavingsGoal("g3", "Bollo e Assicurazione", SavingsGoalCategory.ANNUAL_BILLS, 95_000L, 62_000L, LocalDate.of(2027, 4, 1), true),
        ),
        assets = listOf(
            FamilyAsset("a1", "Conto Deposito 3,5%", AssetKind.SAVINGS_DEPOSIT, 1_250_000L, ""),
            FamilyAsset("a2", "Fondo Pensione Espero", AssetKind.PENSION_FUND, 890_000L, "m-mario"),
            FamilyAsset("a3", "ETF Azionario Globale", AssetKind.INVESTMENT_ETF, 640_000L, ""),
        ),
        household = HouseholdConfig(
            mode = HouseholdMode.SPLIT_EXPENSES,
            members = listOf(memberA, memberB),
            localDeviceId = "dev-mario",
            trustedPeers = listOf(
                TrustedPeer("peer-elena", "Telefono di Elena", "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=", "9F4A2C81E0B3D112", 1_763_460_000_000L, true),
            ),
            entryAttributions = mapOf(
                "e1" to EntryAttribution("m-mario", "m-mario", SplitRule.PERSONAL_100),
                "e2" to EntryAttribution("m-elena", "m-elena", SplitRule.PERSONAL_100),
                "e3" to EntryAttribution("m-mario", "m-mario", SplitRule.EQUAL_50_50),
                "e4" to EntryAttribution("m-elena", "m-elena", SplitRule.EQUAL_50_50),
                "e5" to EntryAttribution("m-mario", "m-mario", SplitRule.PROPORTIONAL_INCOME),
                "e6" to EntryAttribution("m-mario", "m-mario", SplitRule.PERSONAL_100),
                "e7" to EntryAttribution("m-elena", "m-elena", SplitRule.EQUAL_50_50),
            ),
            pendingConflicts = listOf(
                SyncConflict(
                    id = "c-1",
                    localEntry = BudgetEntry("loc-9", LocalDate.of(2026, 11, 17), "Spesa Conad", 4_850L, BudgetCategory.GROCERIES, false, "", null),
                    remoteEntry = BudgetEntry("rem-9", LocalDate.of(2026, 11, 17), "Supermercato Conad", 4_850L, BudgetCategory.GROCERIES, false, "", null),
                    remotePeerName = "Elena",
                    detectedAtEpochMs = 1_763_460_000_000L,
                ),
            ),
        ),
    )

    private val payslips: List<Payslip> = listOf(
        Payslip(
            id = "ps-2026-11",
            indexName = "202611",
            referenceMonth = YearMonth.of(2026, 11),
            netCents = 168_420L,
            grossCents = 219_500L,
            deductionsCents = 51_080L,
            issueType = "Ordinaria",
            administration = "Ministero dell'Istruzione e del Merito",
            producedOn = LocalDate.of(2026, 11, 14),
            payableOn = LocalDate.of(2026, 11, 23),
            earnings = emptyList(),
            deductions = emptyList(),
            pdfStored = true,
        ),
        Payslip(
            id = "ps-2026-10",
            indexName = "202610",
            referenceMonth = YearMonth.of(2026, 10),
            netCents = 164_150L,
            grossCents = 214_200L,
            deductionsCents = 50_050L,
            issueType = "Ordinaria",
            administration = "Ministero dell'Istruzione e del Merito",
            producedOn = LocalDate.of(2026, 10, 15),
            payableOn = LocalDate.of(2026, 10, 23),
            earnings = emptyList(),
            deductions = emptyList(),
            pdfStored = true,
        ),
    )

    private val noipaSnapshot = NoipaSnapshot(
        profile = NoipaProfile(
            displayName = "Mario Rossi",
            qualification = "Assistente Amministrativo",
            salaryBracket = "Fascia 0-8",
            paymentMethod = "Bonifico Bancario",
            ibanLastFour = "4821",
        ),
        payslips = payslips,
        certificates = emptyList(),
        upcomingPayments = emptyList(),
    )

    private val noipaArchive = NoipaArchive(
        school = listOf(
            SchoolPayrollRow(
                SchoolPayrollSection.CONTRACTS,
                listOf("I.C. Galileo Galilei", "RMIC800001", "01/09/2026", "30/06/2027", "Supplenza fino al termine"),
                emptyList(),
                2026,
            ),
            SchoolPayrollRow(
                SchoolPayrollSection.INSTALLMENTS,
                listOf("2026/11", "I.C. Galileo Galilei", "1.684,20", "Autorizzato pagamento", "23/11/2026"),
                emptyList(),
                2026,
            ),
            SchoolPayrollRow(
                SchoolPayrollSection.INSTALLMENTS,
                listOf("2026/10", "I.C. Galileo Galilei", "1.641,50", "Pagato", "23/10/2026"),
                emptyList(),
                2026,
            ),
        ),
        syncedAt = Instant.parse("2026-11-18T08:30:00Z"),
    )

    private val currentService = CurrentService(
        schoolName = "I.C. Galileo Galilei",
        schoolCode = "RMIC800001",
        start = LocalDate.of(2026, 9, 1),
        end = LocalDate.of(2027, 6, 30),
        contract = ContractType.FIXED_TERM_UNTIL_30_JUNE,
        daysThisYear = 79,
    )

    private val absences = listOf(
        Absence("ab-1", AbsenceCategory.SICK_LEAVE, LocalDate.of(2026, 10, 12), LocalDate.of(2026, 10, 14), "INPS-98412", "Influenza"),
        Absence("ab-2", AbsenceCategory.ANNUAL_LEAVE, LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 3), "", "Ponte Ognissanti"),
        Absence("ab-3", AbsenceCategory.PERSONAL_LEAVE, LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 10), "", "Motivi familiari"),
    )

    fun homeState(): HomeUiState {
        val ledger = FamilyBudget.ledger(entries, noipaSnapshot, noipaArchive, plan, today)
        val stats = SpendingStatisticsCalculator.analyze(ledger, month, today)
        val picture = FamilyBudget.picture(ledger, plan, month, today, stats.totalRecommendedReserveCents)
        val dashboard = Dashboard(
            now = LocalDateTime.of(2026, 11, 18, 9, 30),
            userName = "Mario",
            service = currentService,
            sickLeave = SickLeaveCalculator.calculate(absences, currentService.contract, today),
            credits = CreditSchedule.of(noipaSnapshot, noipaArchive, today),
            month = picture,
            budgetStarted = true,
            dueSoon = FamilyBudget.dueItems(plan, today.plusDays(30)),
            currentPayslip = payslips.first(),
            currentMonthPayslips = listOf(payslips.first()),
            currentMonthTotalNetCents = payslips.first().netCents,
            currentPayslipDeltaCents = payslips[0].netCents - payslips[1].netCents,
            previousPayslipMonth = YearMonth.of(2026, 10),
        )
        return HomeUiState.Content(
            dashboard = dashboard,
            amountsHidden = false,
            biometricEnabled = true,
            checklistDismissed = true,
            welcomeDismissed = true,
        )
    }

    fun noipaState(tab: NoipaTab = NoipaTab.TODAY, section: NoipaSection? = null): NoipaUiState =
        NoipaUiState(
            today = today,
            loading = false,
            snapshot = noipaSnapshot,
            archive = noipaArchive,
            derived = NoipaDerivedData.compute(noipaSnapshot, noipaArchive, today),
            session = SessionState.Active(Instant.parse("2026-11-18T12:00:00Z")),
            consentGranted = true,
            tab = tab,
            section = section,
        )

    fun budgetState(tab: BudgetTab): BudgetUiState {
        val ledger = FamilyBudget.ledger(entries, noipaSnapshot, noipaArchive, plan, today)
        val stats = SpendingStatisticsCalculator.analyze(ledger, month, today)
        val picture = FamilyBudget.picture(ledger, plan, month, today, stats.totalRecommendedReserveCents)
        val history = FamilyBudget.history(ledger, today)
        val wallet = Wallet.picture(plan, ledger, today)
        val loans = plan.loans.map(Debts::schedule)
        val netWorth = NetWorthCalculator.calculate(plan, wallet, loans, 140_000L, today)
        val settlement = CoupleSettlementEngine.calculate(entries, plan.household)
        val syncState = HouseholdSyncState(
            hostingPairing = false,
            discoveredPeers = listOf(DiscoveredLanPeer("peer-elena", "Telefono di Elena", "192.168.1.42", 41892, true)),
            scanning = true,
            lastSyncEpochMs = 1_763_460_000_000L,
        )
        return BudgetUiState(
            today = today,
            month = month,
            loading = false,
            tab = tab,
            ledger = ledger,
            plan = plan,
            picture = picture,
            history = history,
            advice = FamilyBudget.advice(picture, history, plan, today),
            upcoming = FamilyBudget.dueItems(plan, today.plusDays(45)),
            tax730 = Tax730Calculator.summarize(entries, plan, emptyList(), today.year, payslips),
            summerFund = Tax730Calculator.summerFund(history, today),
            spendingStats = stats,
            netWorth = netWorth,
            settlement = settlement,
            syncState = syncState,
            wallet = wallet,
            loans = loans,
        )
    }

    fun absencesState(): AbsencesUiState = AbsencesUiState(
        loading = false,
        inService = true,
        absences = absences.toImmutableList(),
        stats = SickLeaveCalculator.calculate(absences, currentService.contract, today),
        leave = LeaveAndNaspiCalculator.leaveSummary(absences, currentService, noipaArchive, today),
        naspi = LeaveAndNaspiCalculator.naspiEstimate(currentService, noipaArchive, noipaSnapshot, today),
    )

    fun careerState(): CareerUiState {
        val periods = listOf(
            ServicePeriod(
                id = "sp-1",
                kind = ServiceKind.PROFILE_SPECIFIC,
                role = AtaProfile.ADMINISTRATIVE_ASSISTANT,
                sector = SchoolSector.STATE,
                start = LocalDate.of(2025, 9, 1),
                end = LocalDate.of(2026, 6, 30),
                schoolName = "I.C. Galileo Galilei",
                schoolCode = "RMIC800001",
            ),
            ServicePeriod(
                id = "sp-2",
                kind = ServiceKind.PROFILE_SPECIFIC,
                role = AtaProfile.ADMINISTRATIVE_ASSISTANT,
                sector = SchoolSector.STATE,
                start = LocalDate.of(2026, 9, 1),
                end = LocalDate.of(2027, 6, 30),
                schoolName = "I.C. Galileo Galilei",
                schoolCode = "RMIC800001",
            ),
        )
        return CareerUiState(
            today = today,
            loading = false,
            tab = CareerTab.HOME,
            scoring = ScoringProfile(target = AtaProfile.ADMINISTRATIVE_ASSISTANT, services = periods),
            effectiveTarget = AtaProfile.ADMINISTRATIVE_ASSISTANT,
            currentService = currentService,
            inService = true,
            summaryGuideDismissed = true,
        )
    }
}
