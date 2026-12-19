package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.MovementType
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class SetAsideItem(
    val description: String,
    val dueDate: LocalDate,
    val amountCents: Long,
    val monthlyCents: Long,
)

data class SetAsidePlan(
    val items: List<SetAsideItem>,
) {
    val monthlyCents: Long
        get() = items.sumOf { it.monthlyCents }

    val totalCents: Long
        get() = items.sumOf { it.amountCents }
}

object SetAside {

    const val HorizonMonths = 6L

    fun plan(plan: FamilyPlan, today: LocalDate): SetAsidePlan {
        val horizon = today.plusMonths(HorizonMonths)
        val items = FamilyBudget.dueItems(plan, horizon)
            .filter { it.category.type == MovementType.EXPENSE && it.date.isAfter(today) }
            .groupBy { it.description }
            .map { (_, occurrences) -> occurrences.minBy { it.date } }
            .sortedBy { it.date }
            .map { due ->
                val months = ChronoUnit.MONTHS.between(today, due.date).coerceAtLeast(1L)
                SetAsideItem(
                    description = due.description,
                    dueDate = due.date,
                    amountCents = due.amountCents,
                    monthlyCents = (due.amountCents + months - 1) / months,
                )
            }
        return SetAsidePlan(items)
    }
}
