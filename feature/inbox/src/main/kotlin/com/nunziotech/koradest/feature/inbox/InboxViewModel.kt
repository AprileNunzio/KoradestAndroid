package com.nunziotech.koradest.feature.inbox

import androidx.lifecycle.ViewModel
import com.nunziotech.koradest.core.inbox.InboxLog
import com.nunziotech.koradest.core.inbox.InboxRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

@HiltViewModel
class InboxViewModel @Inject constructor(
    private val repository: InboxRepository,
) : ViewModel() {

    val log: StateFlow<InboxLog> = repository.log

    fun markRead(id: String) = repository.markRead(id)

    fun markAllRead() = repository.markAllRead()

    fun remove(id: String) = repository.remove(id)

    fun clear() = repository.clear()
}
