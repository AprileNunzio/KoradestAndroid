package com.nunziotech.koradest.feature.privacy

import androidx.lifecycle.ViewModel
import com.nunziotech.koradest.core.push.PushDiagnostics
import com.nunziotech.koradest.core.push.PushDiagnosticsReader
import com.nunziotech.koradest.core.push.PushTopicSubscriber
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@HiltViewModel
class PushDiagnosticsViewModel @Inject constructor(
    private val reader: PushDiagnosticsReader,
    private val subscriber: PushTopicSubscriber,
) : ViewModel() {

    private val _state = MutableStateFlow(reader.read())
    val state: StateFlow<PushDiagnostics> = _state.asStateFlow()

    fun copyToken(onResult: (Boolean) -> Unit) = reader.copyToken(onResult)

    fun refresh() {
        _state.value = reader.read()
    }

    fun retrySubscription() {
        subscriber.resubscribe()
        refresh()
    }
}
