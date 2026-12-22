package com.nunziotech.koradest.core.domain

import com.nunziotech.koradest.core.domain.calc.BankCsvImporter
import com.nunziotech.koradest.core.domain.calc.ConflictResolution
import com.nunziotech.koradest.core.domain.calc.CoupleSettlementEngine
import com.nunziotech.koradest.core.domain.calc.Debts
import com.nunziotech.koradest.core.domain.calc.FamilyBudget
import com.nunziotech.koradest.core.domain.calc.HouseholdSyncMergeEngine
import com.nunziotech.koradest.core.domain.calc.NetWorthCalculator
import com.nunziotech.koradest.core.domain.calc.PayoffMethod
import com.nunziotech.koradest.core.domain.calc.SpendingStatisticsCalculator
import com.nunziotech.koradest.core.domain.calc.Tax730Calculator
import com.nunziotech.koradest.core.domain.calc.Wallet
import com.nunziotech.koradest.core.domain.usecase.SettleDueUseCase
import com.nunziotech.koradest.core.domain.usecase.SettlePlannedItemUseCase
import com.nunziotech.koradest.core.model.Account
import com.nunziotech.koradest.core.model.AccountKind
import com.nunziotech.koradest.core.model.AssetKind
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.Card
import com.nunziotech.koradest.core.model.CardKind
import com.nunziotech.koradest.core.model.EntryAttribution
import com.nunziotech.koradest.core.model.FamilyAsset
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.Frequency
import com.nunziotech.koradest.core.model.HouseholdConfig
import com.nunziotech.koradest.core.model.HouseholdMember
import com.nunziotech.koradest.core.model.HouseholdMode
import com.nunziotech.koradest.core.model.Lease
import com.nunziotech.koradest.core.model.Loan
import com.nunziotech.koradest.core.model.LoanKind
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.PayslipLine
import com.nunziotech.koradest.core.model.PlannedItem
import com.nunziotech.koradest.core.model.SavingsGoal
import com.nunziotech.koradest.core.model.SavingsGoalCategory
import com.nunziotech.koradest.core.model.SettlementRecord
import com.nunziotech.koradest.core.model.SpendingLimit
import com.nunziotech.koradest.core.model.SplitRule
import com.nunziotech.koradest.core.model.TaxCertificate
import com.nunziotech.koradest.core.model.Transfer
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * End-to-end in-memory lifecycle regression suite for Bilancio covering:
 * 1) Single individual (14-month docente/ATA budget with accounts, cards, NoiPA, loans, leases, CSV, 730, seasonality)
 * 2) Multi-member family & couple (2 and 3 members, all split rules, settlements, member deletion, multi-round P2P sync)
 */
class BilancioLifecycleSimulationTest {

    @Test
    fun singleIndividualFullYearLifecycleMaintainsAllFinancialInvariants() = runTest {
        val budget = FakeBudgetRepository()
        val plans = FakeFamilyPlanRepository()
        val settle = SettleDueUseCase(budget, plans, SettlePlannedItemUseCase(budget, plans))

        val start = LocalDate.of(2025, 11, 1)
        val today = LocalDate.of(2026, 12, 9)

        val checking = Account("chk", "Conto Intesa", AccountKind.CHECKING, 250_000L, start, receivesNoipa = true)
        val savings = Account("sav", "Conto Deposito", AccountKind.SAVINGS, 800_000L, start)
        val cash = Account("cash", "Contanti", AccountKind.CASH, 15_000L, start)
        val debit = Card("deb", "Bancomat", CardKind.DEBIT, "chk", start)
        val creditSaldo = Card(
            id = "cc_saldo",
            name = "Visa Saldo",
            kind = CardKind.CREDIT,
            accountId = "chk",
            openingDate = start,
            limitCents = 200_000L,
            closingDay = 31,
            chargeDay = 15,
            includeInMonthlyBudget = true,
        )
        val creditRevolving = Card(
            id = "cc_rev",
            name = "Mastercard Rate",
            kind = CardKind.CREDIT,
            accountId = "chk",
            openingDate = start,
            limitCents = 300_000L,
            closingDay = 31,
            chargeDay = 15,
            installmentCents = 15_000L,
            rateBps = 1_400,
            openingDebtCents = 120_000L,
            includeInMonthlyBudget = true,
        )
        val mortgage = Loan(
            id = "mutuo",
            name = "Mutuo Casa",
            kind = LoanKind.MORTGAGE,
            originalCents = 12_000_000L,
            residualCents = 10_000_000L,
            rateBps = 300,
            installmentCents = 55_000L,
            nextDue = LocalDate.of(2026, 1, 5),
            accountId = "chk",
            dueDay = 5,
        )
        val cessione = Loan(
            id = "cq",
            name = "Cessione del Quinto",
            kind = LoanKind.SALARY_BACKED,
            originalCents = 1_500_000L,
            residualCents = 1_000_000L,
            rateBps = 500,
            installmentCents = 25_000L,
            nextDue = LocalDate.of(2026, 1, 23),
            accountId = "chk",
            dueDay = 23,
        )
        val lease = Lease(
            id = "box",
            name = "Garage",
            rentCents = 10_000L,
            chargesCents = 1_000L,
            nextDue = LocalDate.of(2026, 10, 1),
            endsOn = LocalDate.of(2026, 11, 30),
            accountId = "chk",
            dueDay = 1,
        )
        val gym = PlannedItem(
            id = "gym",
            description = "Palestra",
            amountCents = 5_000L,
            category = BudgetCategory.LEISURE,
            frequency = Frequency.MONTHLY,
            anchor = LocalDate.of(2026, 1, 31),
            settled = 11,
            sourceId = "chk",
        )

        plans.plan.value = FamilyPlan(
            accounts = listOf(checking, savings, cash),
            cards = listOf(debit, creditSaldo, creditRevolving),
            loans = listOf(mortgage, cessione),
            leases = listOf(lease),
            items = listOf(gym),
            limits = listOf(SpendingLimit(BudgetCategory.GROCERIES, 40_000L)),
            savingsGoals = listOf(
                SavingsGoal("g_em", "Fondo Emergenza", SavingsGoalCategory.EMERGENCY_FUND, 1_000_000L, 300_000L),
            ),
            assets = listOf(FamilyAsset("a_casa", "Casa", AssetKind.REAL_ESTATE, 18_000_000L)),
            transfers = listOf(
                Transfer("t1", LocalDate.of(2026, 2, 10), "chk", "sav", 50_000L),
                Transfer("t2", LocalDate.of(2026, 3, 10), "chk", "cash", 10_000L),
            ),
            ignoredNoipaSourceIds = setOf("p_2026_11"),
            noipaIncome = true,
        )

        // 1. Settle 11 mortgage installments (Jan..Nov 2026) and 1 cessione del quinto
        for (m in 1..11) {
            assertTrue(settle("loan:mutuo", LocalDate.of(2026, m, 5)) is Outcome.Success)
        }
        assertTrue(settle("loan:cq", LocalDate.of(2026, 1, 23)) is Outcome.Success)
        assertFalse(
            "withheldFromPay loan must not create orphan source mapping",
            plans.plan.value.sources.keys.any { it.startsWith("loan:cq:") },
        )

        // 2. Lease ends on 2026-11-30: Oct and Nov succeed, Dec must fail
        assertTrue(settle("lease:box", LocalDate.of(2026, 10, 1)) is Outcome.Success)
        assertTrue(settle("lease:box", LocalDate.of(2026, 11, 1)) is Outcome.Success)
        assertTrue("Settling expired lease must fail", settle("lease:box", LocalDate.of(2026, 12, 1)) is Outcome.Failure)

        // 3. Historical seasonal + 2026 expenses + credit card spending
        val entriesToAdd = listOf(
            BudgetEntry("dec25_regali", LocalDate.of(2025, 12, 15), "Regali Natale", 30_000L, BudgetCategory.GIFTS, false, "", null) to "deb",
            BudgetEntry("dec25_bollo", LocalDate.of(2025, 12, 20), "Bollo Auto", 20_000L, BudgetCategory.CAR, false, "", null) to "chk",
            BudgetEntry("dec26_regali", LocalDate.of(2026, 12, 5), "Regali Natale", 10_000L, BudgetCategory.GIFTS, false, "", null) to "cc_saldo",
            BudgetEntry("nov26_spesa_cc", LocalDate.of(2026, 11, 18), "Supermercato Esselunga", 25_000L, BudgetCategory.GROCERIES, false, "", null) to "cc_saldo",
            BudgetEntry("dec26_dentista", LocalDate.of(2026, 12, 2), "Dentista", 40_000L, BudgetCategory.HEALTH, false, "#730", null) to "deb",
            BudgetEntry("dec26_visita_cash", LocalDate.of(2026, 12, 3), "Visita privata", 15_000L, BudgetCategory.HEALTH, false, "#contanti", null) to "cash",
            BudgetEntry("dec26_farmacia_cash", LocalDate.of(2026, 12, 4), "Farmacia Comunale", 5_000L, BudgetCategory.HEALTH, false, "#contanti", null) to "cash",
            BudgetEntry("dec26_assic", LocalDate.of(2026, 6, 1), "Assicurazione vita", 60_000L, BudgetCategory.INSURANCE, false, "", null) to "chk",
        )
        for ((e, src) in entriesToAdd) {
            budget.saveEntry(e)
            plans.update { it.copy(sources = it.sources + (e.id to src)) }
        }

        val payslips = listOf(
            Payslip(
                id = "p_2026_11",
                indexName = "Nov 2026",
                referenceMonth = YearMonth.of(2026, 11),
                netCents = 180_000L,
                grossCents = 240_000L,
                deductionsCents = 60_000L,
                issueType = "Ordinaria",
                administration = "MIM",
                producedOn = LocalDate.of(2026, 11, 15),
                payableOn = LocalDate.of(2026, 11, 23),
                earnings = listOf(PayslipLine("1", "Stipendio", 240_000L)),
                deductions = listOf(PayslipLine("E1", "Fondo Espero", 10_000L)),
                pdfStored = false,
            ),
            Payslip(
                id = "p_2026_12",
                indexName = "Dic 2026",
                referenceMonth = YearMonth.of(2026, 12),
                netCents = 310_000L,
                grossCents = 420_000L,
                deductionsCents = 110_000L,
                issueType = "Ordinaria",
                administration = "MIM",
                producedOn = LocalDate.of(2026, 12, 5),
                payableOn = LocalDate.of(2026, 12, 23),
                earnings = listOf(PayslipLine("1", "Stipendio + 13a", 420_000L)),
                deductions = listOf(PayslipLine("E1", "Fondo Espero", 10_000L)),
                pdfStored = false,
            ),
        )
        val noipa = NoipaSnapshot(
            null,
            payslips,
            listOf(TaxCertificate("cu26", 2026, 2027, 3_000_000L, 600_000L, 40_000L, 15_000L, 0L, 0L, 0L)),
            emptyList(),
        )

        val manualEntries = budget.observeEntries().first()
        val plan = plans.plan.value
        val ledger = FamilyBudget.ledger(manualEntries, noipa, NoipaArchive(), plan, today)

        // Ignored NoiPA credit must NOT appear in automatic ledger
        assertFalse(ledger.any { it.entry.id == "noipa:p_2026_11" })
        assertTrue(ledger.any { it.entry.id == "noipa:p_2026_12" && it.expected })

        // Bank CSV import & deduplication
        val csvText = "\uFEFFData;Descrizione;Importo\n" +
            "23/11/2026;ACCREDITO STIPENDIO NOIPA;1.800,00\n" +
            "01/12/2026;PAGAMENTO POS SUPERMERCATO CONAD VIA ROMA 12;-45,50\n" +
            "01/12/2026;PAGAMENTO POS SUPERMERCATO CONAD VIA MILANO 99;-45,50\n" +
            "02/12/2026;RIMBORSO AMAZON;20,00\n" +
            "02/12/2026;RIMBORSO AMAZON;-20,00\n"
        val imported = BankCsvImporter.parse(csvText, manualEntries)
        assertEquals(5, imported.size)
        assertEquals(0, BankCsvImporter.parse(csvText, manualEntries + imported).size)

        // NetWorthCalculator must include credit card debt in totalLiabilitiesCents
        val wallet = Wallet.picture(plan, ledger, today)
        assertTrue(wallet.cardDebtCents > 0L)
        val loanPlans = plan.loans.map(Debts::schedule)
        val nw = NetWorthCalculator.calculate(plan, wallet, loanPlans, 150_000L, today)
        val expectedLoansResidual = loanPlans.sumOf { it.loan.residualCents }
        val expectedNegativeAccounts = wallet.accounts.sumOf { (-it.balanceCents).coerceAtLeast(0L) }
        assertEquals(
            expectedLoansResidual + expectedNegativeAccounts + wallet.cardDebtCents,
            nw.totalLiabilitiesCents,
        )

        // Tax730Calculator retains full-year mortgage interest in December after 11 paid installments
        val tax = Tax730Calculator.summarize(manualEntries, plan, noipa.certificates, 2026, payslips)
        assertTrue("2026 mortgage interest should reflect full year, got ${tax.mortgageInterestCents}", tax.mortgageInterestCents >= 250_000L)
        assertEquals(15_000L, tax.untraceableExcludedCents)
        assertEquals(45_000L, tax.medicalCents) // Dentista 400 + Farmacia cash 50
        assertEquals(53_000L, tax.insuranceCents) // Capped at 530 EUR

        // Paying saldo credit card statement preserves MonthPicture.availableCents
        val picBeforeCardPay = FamilyBudget.picture(ledger, plan, YearMonth.of(2026, 12), today)
        assertTrue(settle("card:cc_saldo", today) is Outcome.Success)
        val planAfterCardPay = plans.plan.value
        val ledgerAfterCardPay = FamilyBudget.ledger(budget.observeEntries().first(), noipa, NoipaArchive(), planAfterCardPay, today)
        val picAfterCardPay = FamilyBudget.picture(ledgerAfterCardPay, planAfterCardPay, YearMonth.of(2026, 12), today)
        assertEquals(picBeforeCardPay.availableCents, picAfterCardPay.availableCents)

        // Debt payoff avalanche vs snowball works across loans + revolving card
        val allDebts = Debts.debts(plan.loans, wallet.cards, includeMortgage = false)
        val avalanche = Debts.strategy(allDebts, 10_000L, PayoffMethod.AVALANCHE)
        assertTrue(avalanche.with.complete)
        assertTrue((avalanche.savedInterestCents ?: 0L) > 0L)

        // Plan with ONLY excluded SAVINGS account falls back to received - spent - toPay
        val onlySavingsPlan = FamilyPlan(accounts = listOf(savings))
        val onlySavingsLedger = FamilyBudget.ledger(
            listOf(BudgetEntry("sal", LocalDate.of(2026, 12, 1), "Stipendio", 150_000L, BudgetCategory.SALARY, false, "", null)),
            NoipaSnapshot(null, emptyList(), emptyList(), emptyList()),
            NoipaArchive(),
            onlySavingsPlan,
            today,
        )
        val onlySavingsPic = FamilyBudget.picture(onlySavingsLedger, onlySavingsPlan, YearMonth.of(2026, 12), today)
        assertFalse(onlySavingsPic.accountBased)
        assertEquals(150_000L, onlySavingsPic.availableCents)

        // Seasonal statistics match Dec 2025 vs Dec 2026
        val stats = SpendingStatisticsCalculator.analyze(ledger, YearMonth.of(2026, 12), today)
        assertTrue(stats.hasSeasonalData)
        assertEquals(40_000L, stats.totalRecommendedReserveCents)
    }

    @Test
    fun familyMultiMemberSettlementsAndP2pSyncMaintainAllInvariants() {
        val today = LocalDate.of(2026, 12, 9)
        val month = YearMonth.of(2026, 12)

        val alice = HouseholdMember("mA", "Alice", 0, 200_000L, isLocalOwner = true)
        val bob = HouseholdMember("mB", "Bob", 1, 100_000L, isLocalOwner = false)
        val carol = HouseholdMember("mC", "Carol", 2, 100_000L, isLocalOwner = false)

        // 1. 2-member couple: Alice buys 200 EUR groceries (50/50), Bob pays 100 EUR settlement to Alice
        val eGrocery = BudgetEntry("e1", LocalDate.of(2026, 12, 5), "Spesa", 20_000L, BudgetCategory.GROCERIES, false, "", null)
        val coupleHousehold = HouseholdConfig(
            mode = HouseholdMode.SPLIT_EXPENSES,
            members = listOf(alice, bob),
            entryAttributions = mapOf(
                "e1" to EntryAttribution("mA", "mA", SplitRule.EQUAL_50_50),
            ),
            settlements = listOf(
                SettlementRecord("settle:1", LocalDate.of(2026, 12, 6), fromMemberId = "mB", toMemberId = "mA", amountCents = 10_000L),
            ),
        )
        val coupleEntries = listOf(eGrocery)
        val coupleReport = CoupleSettlementEngine.calculate(coupleEntries, coupleHousehold, month)
        assertTrue(coupleReport.transfers.isEmpty())
        assertEquals(20_000L, coupleReport.totalSharedExpensesCents)
        val couplePlan = FamilyPlan(household = coupleHousehold)
        val coupleLedger = FamilyBudget.ledger(coupleEntries, NoipaSnapshot(null, emptyList(), emptyList(), emptyList()), NoipaArchive(), couplePlan, today)
        val couplePic = FamilyBudget.picture(coupleLedger, couplePlan, month, today)
        assertEquals(20_000L, couplePic.spentCents)

        // 2. 3-member family: Alice pays 300 EUR shared (100 each), Bob pays 100 EUR to Alice -> ONLY Carol still owes 100 EUR to Alice!
        val eRent = BudgetEntry("eRent", LocalDate.of(2026, 12, 1), "Affitto", 30_000L, BudgetCategory.RENT_MORTGAGE, false, "", null)
        val family3 = HouseholdConfig(
            mode = HouseholdMode.SPLIT_EXPENSES,
            members = listOf(alice, bob, carol),
            entryAttributions = mapOf(
                "eRent" to EntryAttribution("mA", "mA", SplitRule.EQUAL_50_50),
            ),
            settlements = listOf(
                SettlementRecord("settle:2", LocalDate.of(2026, 12, 6), fromMemberId = "mB", toMemberId = "mA", amountCents = 10_000L),
            ),
        )
        val fam3Report = CoupleSettlementEngine.calculate(listOf(eRent), family3, month)
        assertEquals(10_000L, fam3Report.members.first { it.member.id == "mA" }.netSettlementCents)
        assertEquals(0L, fam3Report.members.first { it.member.id == "mB" }.netSettlementCents)
        assertEquals(-10_000L, fam3Report.members.first { it.member.id == "mC" }.netSettlementCents)
        assertEquals(1, fam3Report.transfers.size)
        assertEquals("mC", fam3Report.transfers.single().fromMember.id)
        assertEquals("mA", fam3Report.transfers.single().toMember.id)
        assertEquals(10_000L, fam3Report.transfers.single().amountCents)

        // 3. Mathematical conservation invariants across all split rules
        val stressEntries = listOf(
            BudgetEntry("s1", LocalDate.of(2026, 12, 2), "Affitto", 99_999L, BudgetCategory.RENT_MORTGAGE, false, "", null),
            BudgetEntry("s2", LocalDate.of(2026, 12, 3), "Bolletta", 13_337L, BudgetCategory.HOUSING_UTILITIES, false, "", null),
            BudgetEntry("s3", LocalDate.of(2026, 12, 4), "Cena", 7_777L, BudgetCategory.EATING_OUT, false, "", null),
            BudgetEntry("s4", LocalDate.of(2026, 12, 5), "Hobby", 4_200L, BudgetCategory.LEISURE, false, "", null),
        )
        val stressHousehold = HouseholdConfig(
            mode = HouseholdMode.SPLIT_EXPENSES,
            members = listOf(alice, bob, carol),
            entryAttributions = mapOf(
                "s1" to EntryAttribution("mA", "mA", SplitRule.PROPORTIONAL_INCOME),
                "s2" to EntryAttribution("mB", "mB", SplitRule.EQUAL_50_50),
                "s3" to EntryAttribution("mC", "mC", SplitRule.CUSTOM_PERCENT, ownerShareBps = 6_000),
                "s4" to EntryAttribution("mA", "mA", SplitRule.PERSONAL_100),
            ),
        )
        val stressReport = CoupleSettlementEngine.calculate(stressEntries, stressHousehold, month)
        assertEquals(0L, stressReport.members.sumOf { it.netSettlementCents })
        assertEquals(stressReport.totalSharedExpensesCents, stressReport.members.sumOf { it.paidSharedCents })
        assertEquals(stressReport.totalSharedExpensesCents, stressReport.members.sumOf { it.owedSharedCents })

        // 4. Multi-round P2P sync convergence between Device A and Device B
        var entriesA = listOf(
            BudgetEntry("a1", LocalDate.of(2026, 12, 1), "Spesa Lidl", 5_000L, BudgetCategory.GROCERIES, false, "", null),
            BudgetEntry("a_dup", LocalDate.of(2026, 12, 5), "Benzina ENI", 6_000L, BudgetCategory.FUEL, false, "", null),
        )
        var attrsA = mapOf(
            "a1" to EntryAttribution("mA", "mA", updatedAtEpochMs = 100L, originDeviceId = "devA"),
            "a_dup" to EntryAttribution("mA", "mA", updatedAtEpochMs = 100L, originDeviceId = "devA"),
        )
        var tombsA = emptyMap<String, Long>()

        var entriesB = listOf(
            BudgetEntry("b1", LocalDate.of(2026, 12, 2), "Farmacia", 3_200L, BudgetCategory.HEALTH, false, "", null),
            BudgetEntry("b_dup", LocalDate.of(2026, 12, 5), "Benzina ENI", 6_000L, BudgetCategory.FUEL, false, "", null),
        )
        var attrsB = mapOf(
            "b1" to EntryAttribution("mB", "mB", updatedAtEpochMs = 110L, originDeviceId = "devB"),
            "b_dup" to EntryAttribution("mB", "mB", updatedAtEpochMs = 120L, originDeviceId = "devB"),
        )
        var tombsB = emptyMap<String, Long>()

        val mA1 = HouseholdSyncMergeEngine.merge(
            entriesA, attrsA, tombsA, emptyList(), emptyList(),
            entriesB, attrsB, tombsB, emptyList(), emptyList(),
            "Bob", 200L,
        )
        assertEquals(1, mA1.newConflicts.size)
        val (resEntriesA, resAttrsA, resTombsA) = HouseholdSyncMergeEngine.resolveConflict(
            mA1.newConflicts.single(), ConflictResolution.KEEP_LOCAL,
            mA1.entries, mA1.attributions, mA1.tombstones, 300L,
        )
        entriesA = resEntriesA; attrsA = resAttrsA; tombsA = resTombsA

        val mB2 = HouseholdSyncMergeEngine.merge(
            entriesB, attrsB, tombsB, emptyList(), emptyList(),
            entriesA, attrsA, tombsA, emptyList(), emptyList(),
            "Alice", 400L,
        )
        entriesB = mB2.entries; attrsB = mB2.attributions; tombsB = mB2.tombstones
        assertEquals(0, mB2.newConflicts.size)
        assertEquals(entriesA.map { it.id }.toSet(), entriesB.map { it.id }.toSet())

        val mKeepBothA = HouseholdSyncMergeEngine.merge(
            listOf(BudgetEntry("ka", LocalDate.of(2026, 12, 8), "Caffè", 500L, BudgetCategory.EATING_OUT, false, "", null)),
            mapOf("ka" to EntryAttribution("mA", "mA", updatedAtEpochMs = 100L, originDeviceId = "devA")),
            emptyMap(), emptyList(), emptyList(),
            listOf(BudgetEntry("kb", LocalDate.of(2026, 12, 8), "Caffè", 500L, BudgetCategory.EATING_OUT, false, "", null)),
            mapOf("kb" to EntryAttribution("mB", "mB", updatedAtEpochMs = 100L, originDeviceId = "devB")),
            emptyMap(), emptyList(), emptyList(),
            "Bob", 500L,
        )
        assertEquals(1, mKeepBothA.newConflicts.size)
        val (kbEntriesA, kbAttrsA, kbTombsA) = HouseholdSyncMergeEngine.resolveConflict(
            mKeepBothA.newConflicts.single(), ConflictResolution.KEEP_BOTH,
            mKeepBothA.entries, mKeepBothA.attributions, mKeepBothA.tombstones, 600L,
        )
        val mKeepBothA2 = HouseholdSyncMergeEngine.merge(
            kbEntriesA, kbAttrsA, kbTombsA, emptyList(), emptyList(),
            listOf(BudgetEntry("kb", LocalDate.of(2026, 12, 8), "Caffè", 500L, BudgetCategory.EATING_OUT, false, "", null)),
            mapOf("kb" to EntryAttribution("mB", "mB", updatedAtEpochMs = 100L, originDeviceId = "devB")),
            emptyMap(), emptyList(), emptyList(),
            "Bob", 700L,
        )
        assertEquals(0, mKeepBothA2.newConflicts.size)
    }

    @Test
    fun twentyFourMonthSingleAndFamilyStressSimulation() {
        // 1. Account-based savings advice must use true monthly net, NEVER cumulative checking balance
        val today = LocalDate.of(2026, 12, 9)
        val bigChecking = Account("chk", "Conto", AccountKind.CHECKING, 1_000_000L, LocalDate.of(2026, 12, 1))
        val plan = FamilyPlan(accounts = listOf(bigChecking), noipaIncome = false)
        val overspentLedger = FamilyBudget.ledger(
            listOf(
                BudgetEntry("inc", LocalDate.of(2026, 12, 2), "Stipendio", 180_000L, BudgetCategory.SALARY, false, "", null),
                BudgetEntry("exp", LocalDate.of(2026, 12, 5), "Spese varie", 220_000L, BudgetCategory.OTHER_EXPENSE, false, "", null),
            ),
            NoipaSnapshot(null, emptyList(), emptyList(), emptyList()),
            NoipaArchive(),
            plan,
            today,
        )
        val overspentPic = FamilyBudget.picture(overspentLedger, plan, YearMonth.of(2026, 12), today)
        val overspentAdvice = FamilyBudget.advice(overspentPic, FamilyBudget.history(overspentLedger, today), plan, today)
        assertFalse(
            "Overspending 2200 EUR on 1800 EUR income must NOT trigger SAVING_WELL even with 10,000 EUR in bank",
            overspentAdvice.any { it.kind == com.nunziotech.koradest.core.domain.calc.BudgetAdviceKind.SAVING_WELL },
        )

        // 2. Seasonal reserve must NOT double-count a recurring rent/bill already in pendingDueItems
        val rentPlanned = PlannedItem("rent", "Affitto", 70_000L, BudgetCategory.RENT_MORTGAGE, Frequency.MONTHLY, LocalDate.of(2026, 12, 28))
        val billPlanned = PlannedItem("luce", "Bolletta Luce", 10_000L, BudgetCategory.HOUSING_UTILITIES, Frequency.MONTHLY, LocalDate.of(2026, 12, 20))
        val planWithDues = FamilyPlan(items = listOf(rentPlanned, billPlanned), noipaIncome = false)
        val histLedger = FamilyBudget.ledger(
            listOf(
                BudgetEntry("r25", LocalDate.of(2025, 12, 28), "Affitto", 70_000L, BudgetCategory.RENT_MORTGAGE, true, "", null),
                BudgetEntry("b25", LocalDate.of(2025, 12, 20), "Bolletta Luce", 22_000L, BudgetCategory.HOUSING_UTILITIES, false, "", null),
                BudgetEntry("x25", LocalDate.of(2025, 12, 15), "Regali Natale", 30_000L, BudgetCategory.GIFTS, false, "", null),
            ),
            NoipaSnapshot(null, emptyList(), emptyList(), emptyList()),
            NoipaArchive(),
            planWithDues,
            today,
        )
        val dues = FamilyBudget.dueItems(planWithDues, YearMonth.of(2026, 12).atEndOfMonth())
        val stats = SpendingStatisticsCalculator.analyze(histLedger, YearMonth.of(2026, 12), today, dues)
        // Affitto 70k already in dues -> 0 reserve; Bolletta Luce 22k - 10k planned = 12k spike; Regali 30k -> total 42k (not 122k!)
        assertEquals(42_000L, stats.totalRecommendedReserveCents)

        // 3. Pre-opening CardPayment must NOT reduce openingDebtCents & credit card REFUND must reduce debt
        val cardOpen = LocalDate.of(2026, 11, 1)
        val cc = Card("cc", "Visa", CardKind.CREDIT, "chk", cardOpen, limitCents = 200_000L, openingDebtCents = 50_000L)
        val cardPlan = FamilyPlan(
            accounts = listOf(Account("chk", "Conto", AccountKind.CHECKING, 300_000L, cardOpen)),
            cards = listOf(cc),
            cardPayments = listOf(
                com.nunziotech.koradest.core.model.CardPayment("cc", LocalDate.of(2026, 10, 31), LocalDate.of(2026, 10, 15), 20_000L),
            ),
            sources = mapOf("ref1" to "cc"),
        )
        val refundLedger = FamilyBudget.ledger(
            listOf(BudgetEntry("ref1", LocalDate.of(2026, 11, 10), "Rimborso Amazon", 12_000L, BudgetCategory.REFUND, false, "", null)),
            NoipaSnapshot(null, emptyList(), emptyList(), emptyList()),
            NoipaArchive(),
            cardPlan,
            today,
        )
        val ccWallet = Wallet.picture(cardPlan, refundLedger, today)
        assertEquals("Pre-opening payment ignored, refund applied: 50000 - 12000 = 38000", 38_000L, ccWallet.cardDebtCents)

        // 4. Overflow-safe monthlyInterest on extreme balance & 50% APR
        val extremeInterest = Wallet.monthlyInterest(10_000_000_000_000L, 5_000)
        assertTrue("Extreme interest must be positive without Long overflow", extremeInterest > 0L)

        // 5. 24-month multi-member family stress loop with SettlementRecord P2P sync convergence
        val members = listOf(
            HouseholdMember("m1", "Giulia", 0, 220_000L, isLocalOwner = true),
            HouseholdMember("m2", "Marco", 1, 180_000L, isLocalOwner = false),
            HouseholdMember("m3", "Elena", 2, 100_000L, isLocalOwner = false),
        )
        var settlementsA = emptyList<SettlementRecord>()
        var settlementsB = emptyList<SettlementRecord>()
        var allEntries = emptyList<BudgetEntry>()
        var allAttrs = emptyMap<String, EntryAttribution>()

        for (mIndex in 0 until 24) {
            val ym = YearMonth.of(2025, 1).plusMonths(mIndex.toLong())
            val d1 = ym.atDay(5)
            val d2 = ym.atDay(12)
            val d3 = ym.atDay(18)
            val e1 = BudgetEntry("e_${ym}_1", d1, "Affitto $ym", 90_000L + mIndex * 100L, BudgetCategory.RENT_MORTGAGE, true, "", null)
            val e2 = BudgetEntry("e_${ym}_2", d2, "Spesa $ym", 33_333L, BudgetCategory.GROCERIES, false, "", null)
            val e3 = BudgetEntry("e_${ym}_3", d3, "Cena $ym", 12_500L, BudgetCategory.EATING_OUT, false, "", null)
            val monthEntries = listOf(e1, e2, e3)
            allEntries = allEntries + monthEntries
            allAttrs = allAttrs + mapOf(
                e1.id to EntryAttribution("m1", "m1", SplitRule.PROPORTIONAL_INCOME, updatedAtEpochMs = 1000L + mIndex),
                e2.id to EntryAttribution("m2", "m2", SplitRule.EQUAL_50_50, updatedAtEpochMs = 1000L + mIndex),
                e3.id to EntryAttribution("m3", "m3", SplitRule.CUSTOM_PERCENT, ownerShareBps = 7_000, updatedAtEpochMs = 1000L + mIndex),
            )
            val cfgBefore = HouseholdConfig(HouseholdMode.SPLIT_EXPENSES, members, entryAttributions = allAttrs, settlements = settlementsA)
            val repBefore = CoupleSettlementEngine.calculate(monthEntries, cfgBefore, ym)
            assertEquals("Net sum must be 0 in $ym", 0L, repBefore.members.sumOf { it.netSettlementCents })

            // Record every suggested transfer on Device A, then sync to Device B!
            val newRecs = repBefore.transfers.mapIndexed { idx, t ->
                SettlementRecord(
                    id = "s_${ym}_$idx",
                    date = ym.atDay(28),
                    fromMemberId = t.fromMember.id,
                    toMemberId = t.toMember.id,
                    amountCents = t.amountCents,
                    updatedAtEpochMs = 2000L + mIndex,
                )
            }
            settlementsA = settlementsA + newRecs
            val syncB = HouseholdSyncMergeEngine.merge(
                localEntries = emptyList(), localAttributions = emptyMap(), localTombstones = emptyMap(),
                localGoals = emptyList(), localAssets = emptyList(),
                remoteEntries = monthEntries, remoteAttributions = allAttrs, remoteTombstones = emptyMap(),
                remoteGoals = emptyList(), remoteAssets = emptyList(),
                remotePeerName = "Giulia", nowEpochMs = 3000L + mIndex,
                localSettlements = settlementsB, remoteSettlements = settlementsA,
            )
            settlementsB = syncB.settlements
            val cfgAfterB = HouseholdConfig(HouseholdMode.SPLIT_EXPENSES, members, entryAttributions = allAttrs, settlements = settlementsB)
            val repAfterB = CoupleSettlementEngine.calculate(monthEntries, cfgAfterB, ym)
            assertTrue("After syncing settlements, $ym must be completely even on Device B", repAfterB.transfers.isEmpty())
            assertEquals(repBefore.totalSharedExpensesCents, repAfterB.totalSharedExpensesCents)
        }
        assertEquals(settlementsA.map { it.id }.toSet(), settlementsB.map { it.id }.toSet())
    }
}
