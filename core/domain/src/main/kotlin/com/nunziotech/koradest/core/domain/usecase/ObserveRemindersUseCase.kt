package com.nunziotech.koradest.core.domain.usecase

import com.nunziotech.koradest.core.domain.calc.CreditSchedule
import com.nunziotech.koradest.core.domain.calc.FamilyBudget
import com.nunziotech.koradest.core.domain.calc.LeaveAndNaspiCalculator
import com.nunziotech.koradest.core.domain.calc.Reminder
import com.nunziotech.koradest.core.domain.calc.ReminderKind
import com.nunziotech.koradest.core.domain.calc.Reminders
import com.nunziotech.koradest.core.domain.calc.WorkingCalendar
import com.nunziotech.koradest.core.domain.repository.CurrentServiceSource
import com.nunziotech.koradest.core.domain.repository.FamilyDueSource
import com.nunziotech.koradest.core.domain.repository.SettingsRepository
import com.nunziotech.koradest.core.domain.repository.VaultRepository
import java.time.Clock
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class ObserveRemindersUseCase @Inject constructor(
    private val familyBudget: ObserveFamilyBudgetUseCase,
    private val currentService: CurrentServiceSource,
    private val vault: VaultRepository,
    private val settings: SettingsRepository,
    private val familyDues: FamilyDueSource,
    private val clock: Clock,
) {
    operator fun invoke(): Flow<List<Reminder>> = combine(
        familyBudget(),
        currentService.observe(),
        vault.observeAll(),
        settings.observe(),
        familyDues.observeUnpaidExpenseDates(),
    ) { data, service, documents, preferences, familyDates ->
        if (!preferences.reminders) {
            emptyList()
        } else {
            val now = LocalDateTime.now(clock)
            val today = now.toLocalDate()
            val extra = buildList {
                val naspi = LeaveAndNaspiCalculator.naspiEstimate(service, data.archive, data.noipa, today)
                if (naspi != null) {
                    add(Reminder(Reminders.morningOf(naspi.contractEnd.minusDays(7)), ReminderKind.CONTRACT_END))
                    add(Reminder(Reminders.morningOf(naspi.optimalDeadline.minusDays(2)), ReminderKind.NASPI_DEADLINE))
                }
                familyDates.forEach { date ->
                    add(Reminder(WorkingCalendar.previousWorkingDay(date.minusDays(1)).atTime(LocalTime.of(9, 0)), ReminderKind.PAYMENT_DUE))
                }
                documents.mapNotNull { it.expiresOn }.forEach { expiry ->
                    add(Reminder(Reminders.morningOf(expiry.minusDays(14)), ReminderKind.DOCUMENT_EXPIRY))
                }
            }
            Reminders.plan(
                dues = FamilyBudget.dueItems(data.plan, today.plusDays(Reminders.HorizonDays)),
                credit = CreditSchedule.of(data.noipa, data.archive, today, preferences.ignoredPendingKeys).next,
                now = now,
                extraDeadlines = extra,
                creditTime = LocalTime.ofSecondOfDay(preferences.paymentReminderMinuteOfDay.coerceIn(0, 1439) * 60L),
            )
        }
    }
}
