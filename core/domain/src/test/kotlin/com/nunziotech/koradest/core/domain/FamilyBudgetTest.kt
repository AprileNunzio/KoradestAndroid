package com.nunziotech.koradest.core.domain

import com.nunziotech.koradest.core.domain.calc.BudgetAdviceKind
import com.nunziotech.koradest.core.domain.calc.FamilyBudget
import com.nunziotech.koradest.core.domain.calc.LedgerOrigin
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.Frequency
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.PlannedItem
import com.nunziotech.koradest.core.model.SpendingLimit
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FamilyBudgetTest {

    private val today = LocalDate.of(2026, 11, 20)

    private fun entry(id: String, cents: Long, category: BudgetCategory, date: LocalDate, source: String? = null) =
        BudgetEntry(id, date, id, cents, category, false, "", source)

    private fun payslip(id: String, month: Int, net: Long) = Payslip(
        id, "", YearMonth.of(2026, month), net, net, 0L, "Stipendi", "MIM", null, null, emptyList(), emptyList(), false,
    )

    private fun snapshot(vararg payslips: Payslip) = NoipaSnapshot(null, payslips.toList(), emptyList(), emptyList())

    @Test
    fun noipaSalariesBecomeIncomeUnlessAlreadyRecordedByHand() {
        val manual = listOf(entry("manuale", 100_000, BudgetCategory.SALARY, today, source = "p1"))
        val ledger = FamilyBudget.ledger(
            manual, snapshot(payslip("p1", 10, 100_000), payslip("p2", 11, 120_000)), NoipaArchive(), FamilyPlan(), today,
        )
        val automatic = ledger.filter { it.origin == LedgerOrigin.NOIPA }
        assertEquals(listOf("noipa:p2"), automatic.map { it.entry.id })
        assertEquals(LocalDate.of(2026, 11, 23), automatic.single().entry.date)
        assertTrue(automatic.single().expected)
        val off = FamilyBudget.ledger(
            manual, snapshot(payslip("p2", 11, 120_000)), NoipaArchive(), FamilyPlan(noipaIncome = false), today,
        )
        assertEquals(1, off.size)
    }

    @Test
    fun monthlyItemsKeepTheirDayAndStartFromTheFirstUnsettled() {
        val rent = PlannedItem(
            "rent", "Affitto", 50_000, BudgetCategory.RENT_MORTGAGE, Frequency.MONTHLY, LocalDate.of(2026, 1, 31), settled = 1,
        )
        assertEquals(LocalDate.of(2026, 2, 28), rent.nextDue)
        assertEquals(LocalDate.of(2026, 3, 31), rent.occurrence(2))
        val due = FamilyBudget.dueItems(FamilyPlan(items = listOf(rent)), LocalDate.of(2026, 4, 1))
        assertEquals(2, due.size)
        assertEquals(listOf(true, false), due.map { it.settleable })
    }

    @Test
    fun availableMoneySubtractsSpentAndStillToPay() {
        val plan = FamilyPlan(
            items = listOf(
                PlannedItem("luce", "Luce", 10_000, BudgetCategory.HOUSING_UTILITIES, Frequency.MONTHLY, LocalDate.of(2026, 11, 27)),
            ),
            limits = listOf(SpendingLimit(BudgetCategory.GROCERIES, 20_000)),
        )
        val ledger = FamilyBudget.ledger(
            listOf(
                entry("stipendio", 150_000, BudgetCategory.SALARY, LocalDate.of(2026, 11, 2)),
                entry("spesa", 30_000, BudgetCategory.GROCERIES, LocalDate.of(2026, 11, 5)),
            ),
            snapshot(), NoipaArchive(), plan, today,
        )
        val picture = FamilyBudget.picture(ledger, plan, YearMonth.from(today), today)
        assertEquals(110_000L, picture.availableCents)
        assertEquals(11, picture.remainingDays)
        assertEquals(10_000L, picture.dailyCents)
        assertTrue(picture.limits.single().exceeded)
        val advice = FamilyBudget.advice(picture, FamilyBudget.history(ledger, today), plan, today).map { it.kind }
        assertTrue(BudgetAdviceKind.LIMIT_EXCEEDED in advice)
        assertTrue(BudgetAdviceKind.SAVING_WELL in advice)
    }

    @Test
    fun emptyBudgetOnlyInvitesToStart() {
        val picture = FamilyBudget.picture(emptyList(), FamilyPlan(), YearMonth.from(today), today)
        val advice = FamilyBudget.advice(picture, FamilyBudget.history(emptyList(), today), FamilyPlan(), today)
        assertEquals(listOf(BudgetAdviceKind.START), advice.map { it.kind })
    }
}
