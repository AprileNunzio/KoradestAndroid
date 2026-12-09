package com.nunziotech.koradest.core.domain

import com.nunziotech.koradest.core.domain.calc.CoupleSettlementEngine
import com.nunziotech.koradest.core.domain.calc.ConflictResolution
import com.nunziotech.koradest.core.domain.calc.HouseholdSyncMergeEngine
import com.nunziotech.koradest.core.domain.calc.NetWorthCalculator
import com.nunziotech.koradest.core.model.Account
import com.nunziotech.koradest.core.model.AccountKind
import com.nunziotech.koradest.core.model.AssetKind
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.EntryAttribution
import com.nunziotech.koradest.core.model.FamilyAsset
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.HouseholdConfig
import com.nunziotech.koradest.core.model.HouseholdMember
import com.nunziotech.koradest.core.model.HouseholdMode
import com.nunziotech.koradest.core.model.SavingsGoal
import com.nunziotech.koradest.core.model.SavingsGoalCategory
import com.nunziotech.koradest.core.model.SplitRule
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HouseholdAndWealthEnginesTest {

    private val memberA = HouseholdMember("m1", "Membro A", 0, 120_000L, isLocalOwner = true)
    private val memberB = HouseholdMember("m2", "Membro B", 1, 80_000L, isLocalOwner = false)

    @Test
    fun proportionalIncomeSplitComputesExactCoupleSettlement() {
        val entries = listOf(
            BudgetEntry("i1", LocalDate.of(2026, 12, 23), "Stipendio A", 120_000L, BudgetCategory.SALARY, true, "", null),
            BudgetEntry("i2", LocalDate.of(2026, 12, 23), "Stipendio B", 80_000L, BudgetCategory.SALARY, true, "", null),
            BudgetEntry("e1", LocalDate.of(2026, 12, 10), "Spesa mensile", 50_000L, BudgetCategory.GROCERIES, false, "", null),
            BudgetEntry("e2", LocalDate.of(2026, 12, 12), "Bolletta luce", 10_000L, BudgetCategory.HOUSING_UTILITIES, false, "", null),
            BudgetEntry("e3", LocalDate.of(2026, 12, 14), "Hobby personale", 5_000L, BudgetCategory.LEISURE, false, "", null),
        )
        val household = HouseholdConfig(
            mode = HouseholdMode.SPLIT_EXPENSES,
            members = listOf(memberA, memberB),
            entryAttributions = mapOf(
                "i1" to EntryAttribution(memberId = "m1"),
                "i2" to EntryAttribution(memberId = "m2"),
                "e1" to EntryAttribution(memberId = "m1", paidByMemberId = "m1", splitRule = SplitRule.PROPORTIONAL_INCOME),
                "e2" to EntryAttribution(memberId = "m2", paidByMemberId = "m2", splitRule = SplitRule.EQUAL_50_50),
                "e3" to EntryAttribution(memberId = "m1", paidByMemberId = "m1", splitRule = SplitRule.PERSONAL_100),
            ),
        )

        val report = CoupleSettlementEngine.calculate(entries, household)
        assertEquals(60_000L, report.totalSharedExpensesCents)
        assertEquals(1, report.transfers.size)
        val transfer = report.transfers.single()
        assertEquals("m2", transfer.fromMember.id)
        assertEquals("m1", transfer.toMember.id)
        assertEquals(15_000L, transfer.amountCents)
    }

    @Test
    fun syncMergeKeepsDistinctSameDaySalariesAndFlagsSameDayDuplicateExpense() {
        val day = LocalDate.of(2026, 12, 23)
        val localSalary = BudgetEntry("a1", day, "Stipendio", 120_000L, BudgetCategory.SALARY, true, "", null)
        val localGrocery = BudgetEntry("a2", day, "Supermercato", 4_500L, BudgetCategory.GROCERIES, false, "", null)
        val remoteSalary = BudgetEntry("b1", day, "Stipendio", 80_000L, BudgetCategory.SALARY, true, "", null)
        val remoteGrocery = BudgetEntry("b2", day, "Supermercato", 4_500L, BudgetCategory.GROCERIES, false, "", null)

        val merged = HouseholdSyncMergeEngine.merge(
            localEntries = listOf(localSalary, localGrocery),
            localAttributions = mapOf(
                "a1" to EntryAttribution("m1", "m1", updatedAtEpochMs = 100L, originDeviceId = "devA"),
                "a2" to EntryAttribution("m1", "m1", updatedAtEpochMs = 100L, originDeviceId = "devA"),
            ),
            localTombstones = emptyMap(),
            localGoals = emptyList(),
            localAssets = emptyList(),
            remoteEntries = listOf(remoteSalary, remoteGrocery),
            remoteAttributions = mapOf(
                "b1" to EntryAttribution("m2", "m2", updatedAtEpochMs = 110L, originDeviceId = "devB"),
                "b2" to EntryAttribution("m2", "m2", updatedAtEpochMs = 120L, originDeviceId = "devB"),
            ),
            remoteTombstones = emptyMap(),
            remoteGoals = emptyList(),
            remoteAssets = emptyList(),
            remotePeerName = "Membro B",
            nowEpochMs = 200L,
        )

        assertEquals(3, merged.entries.size)
        assertTrue(merged.entries.any { it.id == "a1" && it.amountCents == 120_000L })
        assertTrue(merged.entries.any { it.id == "b1" && it.amountCents == 80_000L })
        assertEquals(1, merged.newConflicts.size)
        assertEquals("a2", merged.newConflicts.single().localEntry.id)
        assertEquals("b2", merged.newConflicts.single().remoteEntry.id)

        val (resolvedEntries, _, resolvedTombstones) = HouseholdSyncMergeEngine.resolveConflict(
            conflict = merged.newConflicts.single(),
            resolution = ConflictResolution.KEEP_LOCAL,
            entries = merged.entries,
            attributions = merged.attributions,
            tombstones = merged.tombstones,
            nowEpochMs = 300L,
        )
        assertEquals(3, resolvedEntries.size)
        assertEquals(300L, resolvedTombstones["b2"])
    }

    @Test
    fun netWorthCalculatorComputesWealthRunwayAndMonthlyGoalSavings() {
        val today = LocalDate.of(2026, 12, 9)
        val plan = FamilyPlan(
            accounts = listOf(Account("acc1", "Conto Famiglia", AccountKind.CHECKING, 500_000L, today)),
            savingsGoals = listOf(
                SavingsGoal(
                    id = "g1",
                    name = "Vacanze Estive",
                    category = SavingsGoalCategory.VACATION,
                    targetCents = 240_000L,
                    savedCents = 60_000L,
                    targetDate = LocalDate.of(2027, 6, 1),
                ),
                SavingsGoal(
                    id = "g2",
                    name = "Fondo Emergenza",
                    category = SavingsGoalCategory.EMERGENCY_FUND,
                    targetCents = 1_000_000L,
                    savedCents = 400_000L,
                ),
            ),
            assets = listOf(
                FamilyAsset("as1", "Buoni Fruttiferi", AssetKind.SAVINGS_DEPOSIT, 300_000L),
            ),
        )

        val summary = NetWorthCalculator.calculate(
            plan = plan,
            wallet = null,
            loans = emptyList(),
            averageMonthlyExpenseCents = 150_000L,
            today = today,
        )

        assertEquals(1_260_000L, summary.netWorthCents)
        assertEquals(6.0, summary.emergencyRunwayMonths, 0.01)
        assertEquals(30_000L, summary.monthlyGoalsNeededCents)
        assertEquals(25, summary.goalProjections.first { it.goal.id == "g1" }.progressPercent)
    }

    @Test
    fun proportionalSplitUsesObservedIncomeRegardlessOfEntryOrderAndFallsBackToEqualWhenAllZero() {
        val m1 = HouseholdMember("m1", "A", 0, 0L, isLocalOwner = true)
        val m2 = HouseholdMember("m2", "B", 1, 0L, isLocalOwner = false)
        // Expense appears BEFORE incomes (as happens in newest-first ledger)
        val entries = listOf(
            BudgetEntry("e1", LocalDate.of(2026, 12, 25), "Affitto", 100_000L, BudgetCategory.RENT_MORTGAGE, false, "", null),
            BudgetEntry("i1", LocalDate.of(2026, 12, 23), "Stipendio A", 300_000L, BudgetCategory.SALARY, true, "", null),
            BudgetEntry("i2", LocalDate.of(2026, 12, 23), "Stipendio B", 100_000L, BudgetCategory.SALARY, true, "", null),
        )
        val household = HouseholdConfig(
            mode = HouseholdMode.SPLIT_EXPENSES,
            members = listOf(m1, m2),
            entryAttributions = mapOf(
                "i1" to EntryAttribution(memberId = "m1"),
                "i2" to EntryAttribution(memberId = "m2"),
                "e1" to EntryAttribution(memberId = "m1", paidByMemberId = "m1", splitRule = SplitRule.PROPORTIONAL_INCOME),
            ),
        )
        val report = CoupleSettlementEngine.calculate(entries, household)
        val aSummary = report.members.first { it.member.id == "m1" }
        val bSummary = report.members.first { it.member.id == "m2" }
        assertEquals(75_000L, aSummary.owedSharedCents)
        assertEquals(25_000L, bSummary.owedSharedCents)

        // When all incomes are zero, falls back cleanly to 50/50
        val zeroEntries = listOf(
            BudgetEntry("e1", LocalDate.of(2026, 12, 25), "Affitto", 100_000L, BudgetCategory.RENT_MORTGAGE, false, "", null),
        )
        val zeroReport = CoupleSettlementEngine.calculate(zeroEntries, household)
        assertEquals(50_000L, zeroReport.members.first { it.member.id == "m1" }.owedSharedCents)
        assertEquals(50_000L, zeroReport.members.first { it.member.id == "m2" }.owedSharedCents)
    }
}
