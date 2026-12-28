@file:UseSerializers(LocalDateSerializer::class, YearMonthSerializer::class, InstantSerializer::class)

package com.nunziotech.koradest.core.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import java.time.Instant

enum class ConsentType { PAYROLL_SYNC, HEALTH_DATA }

@Serializable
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
    DATA_RESTORE,
    DATA_ERASURE,
    RETENTION_PURGE,
    SESSION_LOGIN,
    SESSION_LOGOUT,
    APP_LOCK_ENABLED,
    APP_LOCK_DISABLED,
    PAYSLIP_PDF_OPENED,
}

@Serializable
data class AuditLogEntry(
    val id: Long,
    val timestamp: Instant,
    val action: AuditAction,
    val subject: String,
)

@Serializable
data class RetentionPolicy(val years: Int?) {
    companion object {
        val Disabled = RetentionPolicy(null)
        val AllowedYears = listOf(1, 2, 3, 5, 10)
    }
}

enum class ThemeSetting { SYSTEM, LIGHT, DARK }

enum class ThemePalette { AUTOMATIC, AZURE, ROSE, CLASSIC }

@Serializable
data class AppSettings(
    val theme: ThemeSetting = ThemeSetting.LIGHT,
    val dynamicColor: Boolean = true,
    val highContrast: Boolean = false,
    val palette: ThemePalette = ThemePalette.AUTOMATIC,
    val biometricLockEnabled: Boolean = true,
    val lockTimeoutSeconds: Int = 30,
    val retention: RetentionPolicy = RetentionPolicy.Disabled,
    val reminders: Boolean = true,
    val hideAmounts: Boolean = false,
    val onboardingChecklistDismissed: Boolean = false,
    val homeWelcomeDismissed: Boolean = false,
    val hasChildrenDeclared: Boolean = false,
    val careerSummaryGuideDismissed: Boolean = false,
    val easyReading: Boolean = false,
    val textScale: Float = DefaultScale,
    val uiScale: Float = DefaultScale,
    val assistantMascotEnabled: Boolean = true,
    val paymentReminderMinuteOfDay: Int = DefaultPaymentReminderMinuteOfDay,
    val ignoredPendingKeys: Set<String> = emptySet(),
) {
    companion object {
        const val DefaultScale = 1.0f
        const val MinTextScale = 0.80f
        const val MaxTextScale = 1.50f
        const val MinUiScale = 0.80f
        const val MaxUiScale = 1.25f
        const val DefaultPaymentReminderMinuteOfDay = 7 * 60
        const val MinutesPerDay = 24 * 60
        val AllowedLockTimeouts = listOf(0, 30, 60, 300)
    }
}

enum class ExportFormat { JSON, PDF }

data class BackupSummary(
    val formatVersion: Int,
    val generatedAt: Instant,
    val servicesCount: Int,
    val titlesCount: Int,
    val absencesCount: Int,
    val movementsCount: Int,
    val payslipsCount: Int,
    val hasProfile: Boolean,
    val vaultDocumentsCount: Int = 0,
    val cachedPdfsCount: Int = 0,
)
