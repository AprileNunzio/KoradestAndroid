package com.nunziotech.koradest.core.domain.usecase

import com.nunziotech.koradest.core.domain.repository.BudgetRepository
import com.nunziotech.koradest.core.domain.repository.ConsentRepository
import com.nunziotech.koradest.core.domain.repository.NoipaRepository
import com.nunziotech.koradest.core.model.AnnualSalary
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.ConsentType
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.SalaryConfig
import javax.inject.Inject
import kotlinx.coroutines.flow.firstOrNull

class LoadAnnualSalaryUseCase @Inject constructor(
    private val repository: NoipaRepository,
    private val consents: ConsentRepository,
) {
    suspend operator fun invoke(year: Int): Outcome<AnnualSalary> =
        if (consents.isGranted(ConsentType.PAYROLL_SYNC)) repository.annualSalary(year) else Outcome.Failure(AppError.ConsentMissing)
}

class ApplyAnnualSalaryToBudgetUseCase @Inject constructor(private val budget: BudgetRepository) {
    suspend operator fun invoke(salary: AnnualSalary): Outcome<Unit> {
        val current = budget.observeSalaryConfig().firstOrNull()
        val config = SalaryConfig(
            grossAnnualCents = salary.grossCents,
            estimatedNetMonthlyCents = salary.averageNetMonthlyCents,
            loanInstallmentCents = current?.loanInstallmentCents ?: 0L,
            tanBasisPoints = current?.tanBasisPoints ?: 0,
            taegBasisPoints = current?.taegBasisPoints ?: 0,
            payDayOfMonth = current?.payDayOfMonth ?: DefaultPayDay,
        )
        SalaryConfig.validate(config)?.let { return Outcome.Failure(it) }
        return budget.saveSalaryConfig(config)
    }

    private companion object {
        const val DefaultPayDay = 23
    }
}
