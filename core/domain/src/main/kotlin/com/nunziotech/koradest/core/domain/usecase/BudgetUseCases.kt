package com.nunziotech.koradest.core.domain.usecase

import com.nunziotech.koradest.core.domain.calc.BudgetCalculator
import com.nunziotech.koradest.core.domain.calc.BudgetSummary
import com.nunziotech.koradest.core.domain.repository.BudgetRepository
import com.nunziotech.koradest.core.domain.repository.FamilyPlanRepository
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.SalaryConfig
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

data class BudgetOverview(
    val entries: List<BudgetEntry>,
    val summary: BudgetSummary,
    val salaryConfig: SalaryConfig?,
)

class ObserveBudgetUseCase @Inject constructor(private val repository: BudgetRepository) {
    operator fun invoke(): Flow<BudgetOverview> =
        combine(repository.observeEntries(), repository.observeSalaryConfig()) { entries, config ->
            BudgetOverview(entries, BudgetCalculator.summarize(entries), config)
        }
}

class SaveBudgetEntryUseCase @Inject constructor(private val repository: BudgetRepository) {
    suspend operator fun invoke(entry: BudgetEntry): Outcome<Unit> {
        val error = BudgetEntry.validate(entry)
        return if (error != null) Outcome.Failure(error) else repository.saveEntry(entry)
    }
}

class DeleteBudgetEntryUseCase @Inject constructor(private val repository: BudgetRepository) {
    suspend operator fun invoke(id: String): Outcome<Unit> = repository.deleteEntry(id)
}

class SaveSalaryConfigUseCase @Inject constructor(private val repository: BudgetRepository) {
    suspend operator fun invoke(config: SalaryConfig): Outcome<Unit> {
        val error = SalaryConfig.validate(config)
        return if (error != null) Outcome.Failure(error) else repository.saveSalaryConfig(config)
    }
}

class ResetFamilyBudgetUseCase @Inject constructor(
    private val budget: BudgetRepository,
    private val plans: FamilyPlanRepository,
) {
    suspend operator fun invoke(): Outcome<Int> {
        val entries = budget.observeEntries().first()
        var deleted = 0
        for (entry in entries) {
            when (val outcome = budget.deleteEntry(entry.id)) {
                is Outcome.Failure -> return outcome
                is Outcome.Success -> deleted++
            }
        }
        return when (val planOutcome = plans.update { FamilyPlan() }) {
            is Outcome.Failure -> planOutcome
            is Outcome.Success -> Outcome.Success(deleted)
        }
    }
}

