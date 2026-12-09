package com.nunziotech.koradest.widget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.usecase.ObserveDashboardUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveSettingsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@HiltViewModel
class WidgetSyncViewModel @Inject constructor(
    observeDashboard: ObserveDashboardUseCase,
    observeSettings: ObserveSettingsUseCase,
    updater: KoradestWidgetUpdater,
) : ViewModel() {

    init {
        viewModelScope.launch {
            try {
                combine(
                    observeDashboard(),
                    observeSettings().map { it.hideAmounts }.distinctUntilChanged(),
                ) { dashboard, _ -> dashboard }
                    .collect { dashboard ->
                        try {
                            updater.update(dashboard)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            // Keep widget sync errors from crashing the app
                        }
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep flow errors from crashing the app
            }
        }
    }
}
