package com.nunziotech.koradest.core.domain.usecase

import com.nunziotech.koradest.core.domain.calc.CreditSchedule
import com.nunziotech.koradest.core.domain.calc.FamilyBudget
import com.nunziotech.koradest.core.domain.calc.Reminder
import com.nunziotech.koradest.core.domain.calc.Reminders
import com.nunziotech.koradest.core.domain.repository.SettingsRepository
import java.time.Clock
import java.time.LocalDateTime
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class ObserveRemindersUseCase @Inject constructor(
    private val familyBudget: ObserveFamilyBudgetUseCase,
    private val settings: SettingsRepository,
    private val clock: Clock,
) {
    operator fun invoke(): Flow<List<Reminder>> = combine(familyBudget(), settings.observe()) { data, preferences ->
        if (!preferences.reminders) {
            emptyList()
        } else {
            val now = LocalDateTime.now(clock)
            val today = now.toLocalDate()
            Reminders.plan(
                FamilyBudget.dueItems(data.plan, today.plusDays(Reminders.HorizonDays)),
                CreditSchedule.of(data.noipa, data.archive, today).next,
                now,
            )
        }
    }
}
