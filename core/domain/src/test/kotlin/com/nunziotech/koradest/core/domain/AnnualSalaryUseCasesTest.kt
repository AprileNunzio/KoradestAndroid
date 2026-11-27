package com.nunziotech.koradest.core.domain

import com.nunziotech.koradest.core.domain.usecase.ApplyAnnualSalaryToBudgetUseCase
import com.nunziotech.koradest.core.model.AnnualSalary
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.SalaryConfig
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class AnnualSalaryUseCasesTest {

    private val salary = AnnualSalary(2026, 2_450_000L, 1_800_040L, null, null, emptyList())

    @Test
    fun averageNetMonthlyIsFloorOfTwelfth() {
        assertEquals(150_003L, salary.averageNetMonthlyCents)
    }

    @Test
    fun applyingSalaryKeepsExistingLoanAndPayDay() = runBlocking {
        val budget = FakeBudgetRepository()
        budget.config.value = SalaryConfig(2_000_000L, 120_000L, 25_000L, 0, 0, 27)
        val result = ApplyAnnualSalaryToBudgetUseCase(budget)(salary)
        assertEquals(Outcome.Success(Unit), result)
        val saved = budget.config.value!!
        assertEquals(2_450_000L, saved.grossAnnualCents)
        assertEquals(150_003L, saved.estimatedNetMonthlyCents)
        assertEquals(25_000L, saved.loanInstallmentCents)
        assertEquals(27, saved.payDayOfMonth)
    }

    @Test
    fun applyingSalaryWithoutConfigUsesNoipaPayDay() = runBlocking {
        val budget = FakeBudgetRepository()
        ApplyAnnualSalaryToBudgetUseCase(budget)(salary)
        assertEquals(23, budget.config.value!!.payDayOfMonth)
    }
}
