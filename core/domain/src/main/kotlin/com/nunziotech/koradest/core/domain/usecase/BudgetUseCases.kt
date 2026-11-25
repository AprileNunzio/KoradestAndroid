package com.nunziotech.koradest.core.domain.usecase

import com.nunziotech.koradest.core.domain.calc.BudgetCalculator
import com.nunziotech.koradest.core.domain.calc.BudgetSummary
import com.nunziotech.koradest.core.domain.repository.BudgetRepository
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.SalaryConfig
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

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

