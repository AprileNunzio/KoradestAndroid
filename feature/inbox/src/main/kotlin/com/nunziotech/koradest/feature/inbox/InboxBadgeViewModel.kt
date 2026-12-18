package com.nunziotech.koradest.feature.inbox

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.inbox.InboxRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class InboxBadgeViewModel @Inject constructor(
    repository: InboxRepository,
) : ViewModel() {

    val unreadCount: StateFlow<Int> = repository.log
        .map { it.unreadCount }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(StopTimeoutMillis), repository.unreadCount())

    private companion object {
        const val StopTimeoutMillis = 5_000L
    }
}
