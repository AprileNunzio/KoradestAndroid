package com.nunziotech.koradest.feature.noipa

import com.nunziotech.koradest.core.domain.repository.SessionState
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.Payslip

enum class NoipaPane { HUB, LOGIN }

enum class PendingAction { LOGIN, SYNC }

data class NoipaUiState(
    val loading: Boolean = true,
    val snapshot: NoipaSnapshot = NoipaSnapshot(null, emptyList(), emptyList(), emptyList()),
    val session: SessionState = SessionState.SignedOut,
    val consentGranted: Boolean = false,
    val pane: NoipaPane = NoipaPane.HUB,
    val busy: Boolean = false,
    val consentPrompt: PendingAction? = null,
    val signOutPrompt: Boolean = false,
    val selectedYear: Int? = null,
    val selectedPayslipId: String? = null,
    val failure: AppError? = null,
    val syncedNotice: Boolean = false,
) {
    val selectedPayslip: Payslip?
        get() = snapshot.payslips.firstOrNull { it.id == selectedPayslipId }
}

sealed interface NoipaEvent {
    data object LoginClicked : NoipaEvent
    data object LoginCompleted : NoipaEvent
    data object LoginCancelled : NoipaEvent
    data object SyncClicked : NoipaEvent
    data object SignOutClicked : NoipaEvent
    data object SignOutConfirmed : NoipaEvent
    data object SignOutDismissed : NoipaEvent
    data class ConsentAnswered(val granted: Boolean) : NoipaEvent
    data class YearSelected(val year: Int) : NoipaEvent
    data class PayslipSelected(val id: String?) : NoipaEvent
    data object FeedbackShown : NoipaEvent
}
