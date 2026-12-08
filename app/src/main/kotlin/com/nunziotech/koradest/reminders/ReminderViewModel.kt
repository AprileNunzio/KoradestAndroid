package com.nunziotech.koradest.reminders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.usecase.ObserveRemindersUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@HiltViewModel
class ReminderViewModel @Inject constructor(
    observeReminders: ObserveRemindersUseCase,
    scheduler: ReminderScheduler,
) : ViewModel() {

    init {
        viewModelScope.launch {
            observeReminders().distinctUntilChanged().collect(scheduler::replace)
        }
    }
}
