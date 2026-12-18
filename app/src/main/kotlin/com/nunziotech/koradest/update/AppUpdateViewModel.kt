package com.nunziotech.koradest.update

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.appupdate.AppUpdateState
import com.nunziotech.koradest.core.appupdate.InAppUpdateController
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class AppUpdateViewModel @Inject constructor(
    private val controller: InAppUpdateController,
) : ViewModel() {

    val state: StateFlow<AppUpdateState> = controller.state

    fun onRestartRequested() {
        viewModelScope.launch { controller.completeUpdate() }
    }

    fun onDismissed() {
        controller.dismiss()
    }
}
