package com.nunziotech.koradest.core.model

enum class NoipaSyncStage {
    IDLE,
    PROFILE_AND_PAYSLIPS,
    RECENT_CONTRACTS_AND_PAYMENTS,
    PAYMENT_DETAILS,
    DOCUMENTS_AND_SALARY,
    ARCHIVE_HISTORY,
}

data class NoipaSyncProgress(
    val active: Boolean = false,
    val stage: NoipaSyncStage = NoipaSyncStage.IDLE,
    val completedSteps: Int = 0,
    val totalSteps: Int = TotalSyncSteps,
) {
    val fraction: Float
        get() = if (totalSteps <= 0) 0f else (completedSteps.toFloat() / totalSteps).coerceIn(0f, 1f)

    val isLoadingPayslips: Boolean
        get() = active && completedSteps < 1

    val isLoadingContracts: Boolean
        get() = active && completedSteps < 2

    val isLoadingPayments: Boolean
        get() = active && completedSteps < 3

    val isLoadingProfile: Boolean
        get() = active && completedSteps < 4

    val isLoadingDocumentsAndHistory: Boolean
        get() = active && completedSteps < totalSteps

    companion object {
        const val TotalSyncSteps = 5
    }
}
