package com.nunziotech.koradest.reminders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.usecase.ObserveNoipaArchiveUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveRemindersUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveSettingsUseCase
import com.nunziotech.koradest.notifications.DailyPaymentCheckScheduler
import com.nunziotech.koradest.notifications.PaymentStatusMonitor
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@HiltViewModel
class ReminderViewModel @Inject constructor(
    observeReminders: ObserveRemindersUseCase,
    observeArchive: ObserveNoipaArchiveUseCase,
    observeSettings: ObserveSettingsUseCase,
    scheduler: ReminderScheduler,
    dailyCheckScheduler: DailyPaymentCheckScheduler,
    paymentStatusMonitor: PaymentStatusMonitor,
) : ViewModel() {

    init {
        viewModelScope.launch {
            try {
                observeSettings()
                    .map { it.reminders }
                    .distinctUntilChanged()
                    .collect { enabled ->
                        if (enabled) dailyCheckScheduler.scheduleNext() else dailyCheckScheduler.cancel()
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep scheduling errors from crashing the app
            }
        }
        viewModelScope.launch {
            try {
                observeReminders().distinctUntilChanged().collect { reminders ->
                    try {
                        scheduler.replace(reminders)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // Keep alarm scheduling errors from crashing the app
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep reminder observation errors from crashing the app
            }
        }
        viewModelScope.launch {
            try {
                observeArchive().distinctUntilChanged().collect { archive ->
                    if (archive.syncedAt != null) {
                        try {
                            paymentStatusMonitor.evaluateAndNotify(allowRemoteVerify = false)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            // Keep notification evaluation errors from crashing the app
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep archive observation errors from crashing the app
            }
        }
    }
}
