package com.nunziotech.koradest.core.model

import java.time.Instant

enum class ConsentType { PAYROLL_SYNC, HEALTH_DATA }

data class ConsentRecord(
    val type: ConsentType,
    val granted: Boolean,
    val changedAt: Instant,
    val policyVersion: Int,
)

enum class AuditAction {
    CONSENT_GRANTED,
    CONSENT_REVOKED,
    PAYROLL_SYNC,
    DATA_EXPORT,
    DATA_ERASURE,
    RETENTION_PURGE,
    SESSION_LOGIN,
    SESSION_LOGOUT,
    APP_LOCK_ENABLED,
    APP_LOCK_DISABLED,
    PAYSLIP_PDF_OPENED,
}

data class AuditLogEntry(
    val id: Long,
    val timestamp: Instant,
    val action: AuditAction,
    val subject: String,
)

data class RetentionPolicy(val years: Int?) {
    companion object {
        val Disabled = RetentionPolicy(null)
        val AllowedYears = listOf(1, 2, 3, 5, 10)
    }
}
