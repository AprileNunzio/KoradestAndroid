package com.nunziotech.koradest.reminders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.usecase.ObserveNoipaArchiveUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveRemindersUseCase
import com.nunziotech.koradest.notifications.DailyPaymentCheckScheduler
import com.nunziotech.koradest.notifications.PaymentStatusMonitor
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@HiltViewModel
class ReminderViewModel @Inject constructor(
    observeReminders: ObserveRemindersUseCase,
    observeArchive: ObserveNoipaArchiveUseCase,
    scheduler: ReminderScheduler,
    dailyCheckScheduler: DailyPaymentCheckScheduler,
    paymentStatusMonitor: PaymentStatusMonitor,
) : ViewModel() {

    init {
        dailyCheckScheduler.scheduleNext()
        viewModelScope.launch {
            observeReminders().distinctUntilChanged().collect(scheduler::replace)
        }
        viewModelScope.launch {
            observeArchive().distinctUntilChanged().collect { archive ->
                if (archive.syncedAt != null) {
                    paymentStatusMonitor.evaluateAndNotify(allowRemoteVerify = false)
                }
            }
        }
    }
}
