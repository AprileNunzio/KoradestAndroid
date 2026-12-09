package com.nunziotech.koradest.core.domain.usecase

import com.nunziotech.koradest.core.domain.repository.BudgetRepository
import com.nunziotech.koradest.core.domain.repository.FamilyPlanRepository
import com.nunziotech.koradest.core.domain.repository.NoipaRepository
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.PlannedItem
import com.nunziotech.koradest.core.model.SpendingLimit
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

data class FamilyBudgetData(
    val entries: List<BudgetEntry>,
    val plan: FamilyPlan,
    val noipa: NoipaSnapshot,
    val archive: NoipaArchive,
)

class ObserveFamilyBudgetUseCase @Inject constructor(
    private val budget: BudgetRepository,
    private val plans: FamilyPlanRepository,
    private val noipa: NoipaRepository,
) {
    operator fun invoke(): Flow<FamilyBudgetData> = combine(
        budget.observeEntries(),
        plans.observe(),
        noipa.observeSnapshot(),
        noipa.observeArchive(),
    ) { entries, plan, snapshot, archive -> FamilyBudgetData(entries, plan, snapshot, archive) }
}

class SavePlannedItemUseCase @Inject constructor(private val plans: FamilyPlanRepository) {
    suspend operator fun invoke(item: PlannedItem): Outcome<Unit> {
        val error = PlannedItem.validate(item)
        return if (error != null) {
            Outcome.Failure(error)
        } else {
            plans.update { plan -> plan.copy(items = plan.items.filterNot { it.id == item.id } + item) }
        }
    }
}

class DeletePlannedItemUseCase @Inject constructor(private val plans: FamilyPlanRepository) {
    suspend operator fun invoke(id: String): Outcome<Unit> =
        plans.update { plan -> plan.copy(items = plan.items.filterNot { it.id == id }) }
}

class SettlePlannedItemUseCase @Inject constructor(
    private val budget: BudgetRepository,
    private val plans: FamilyPlanRepository,
) {
    suspend operator fun invoke(id: String, paidOn: LocalDate): Outcome<Unit> {
        val item = plans.observe().first().items.firstOrNull { it.id == id }
        val due = item?.nextDue ?: return Outcome.Failure(AppError.Validation("item"))
        val saved = budget.saveEntry(
            BudgetEntry(
                id = "plan:$id:$due",
                date = minOf(due, paidOn),
                description = item.description,
                amountCents = item.amountCents,
                category = item.category,
                recurring = true,
                notes = "",
                sourcePayslipId = null,
            ),
        )
        if (saved is Outcome.Failure) return saved
        return plans.update { plan ->
            plan.copy(
                items = plan.items.map { if (it.id == id) it.copy(settled = item.settled + 1) else it },
                sources = if (item.sourceId.isBlank()) plan.sources
                else plan.sources + ("plan:$id:$due" to item.sourceId),
            )
        }
    }
}

class SetSpendingLimitUseCase @Inject constructor(private val plans: FamilyPlanRepository) {
    suspend operator fun invoke(category: BudgetCategory, monthlyCents: Long): Outcome<Unit> = plans.update { plan ->
        val others = plan.limits.filterNot { it.category == category }
        plan.copy(limits = if (monthlyCents > 0L) others + SpendingLimit(category, monthlyCents) else others)
    }
}

class SetNoipaIncomeUseCase @Inject constructor(private val plans: FamilyPlanRepository) {
    suspend operator fun invoke(enabled: Boolean): Outcome<Unit> = plans.update { it.copy(noipaIncome = enabled) }
}

class SetNoipaCreditIgnoredUseCase @Inject constructor(private val plans: FamilyPlanRepository) {
    suspend operator fun invoke(sourceId: String, ignored: Boolean): Outcome<Unit> = plans.update { plan ->
        val next = if (ignored) plan.ignoredNoipaSourceIds + sourceId else plan.ignoredNoipaSourceIds - sourceId
        plan.copy(ignoredNoipaSourceIds = next)
    }
}
