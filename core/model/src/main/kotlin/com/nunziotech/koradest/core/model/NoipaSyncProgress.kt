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

    /** Stage 1 (profilo + cedolini) non ancora completato. */
    val isLoadingPayslips: Boolean
        get() = active && completedSteps < 1

    /** Stage 2 (contratti e servizi recenti) non ancora completato. */
    val isLoadingContracts: Boolean
        get() = active && completedSteps < 2

    /** Stage 3 (rate e date di esigibilità) non ancora completato. */
    val isLoadingPayments: Boolean
        get() = active && completedSteps < 3

    /** Stage 4 (anagrafica, documenti, CU, retribuzioni annuali) non ancora completato. */
    val isLoadingProfile: Boolean
        get() = active && completedSteps < 4

    /** Stage 4–5 (CU, retribuzioni annuali, ritenute e storico completo) non ancora completato. */
    val isLoadingDocumentsAndHistory: Boolean
        get() = active && completedSteps < totalSteps

    companion object {
        const val TotalSyncSteps = 5
    }
}
