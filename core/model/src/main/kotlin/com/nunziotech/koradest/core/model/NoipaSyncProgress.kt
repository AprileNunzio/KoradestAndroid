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

    companion object {
        const val TotalSyncSteps = 5
    }
}
