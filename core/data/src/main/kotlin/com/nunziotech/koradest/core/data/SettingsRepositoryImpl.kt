package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.domain.repository.SettingsRepository
import com.nunziotech.koradest.core.model.AppSettings
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.RetentionPolicy
import com.nunziotech.koradest.core.model.ThemePalette
import com.nunziotech.koradest.core.model.ThemeSetting
import com.nunziotech.koradest.core.security.SecurePreferences
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

@Singleton
internal class SecureSettingsRepository @Inject constructor(
    private val preferences: SecurePreferences,
) : SettingsRepository {

    override fun observe(): Flow<AppSettings> {
        val defaults = AppSettings()
        val sources: List<Flow<Any?>> = listOf(
            preferences.observeString(Theme),
            preferences.observeBoolean(Dynamic, defaults.dynamicColor),
            preferences.observeBoolean(HighContrast, defaults.highContrast),
            preferences.observeBoolean(Lock, defaults.biometricLockEnabled),
            preferences.observeLong(LockTimeout),
            preferences.observeLong(Retention),
            preferences.observeBoolean(Reminders, defaults.reminders),
            preferences.observeBoolean(HideAmounts, defaults.hideAmounts),
            preferences.observeBoolean(ChecklistDismissed, defaults.onboardingChecklistDismissed),
            preferences.observeBoolean(HomeWelcomeDismissed, defaults.homeWelcomeDismissed),
            preferences.observeBoolean(HasChildrenDeclared, defaults.hasChildrenDeclared),
            preferences.observeBoolean(CareerSummaryGuideDismissed, defaults.careerSummaryGuideDismissed),
            preferences.observeBoolean(EasyReading, defaults.easyReading),
            preferences.observeBoolean(AssistantMascot, defaults.assistantMascotEnabled),
            preferences.observeLong(PaymentReminderTime),
            preferences.observeString(Palette),
            preferences.observeString(IgnoredPendingKeys),
            preferences.observeString(TextScale),
            preferences.observeString(UiScale),
        )
        return combine(sources) { values ->
            AppSettings(
                theme = (values[0] as String?)?.let { name -> ThemeSetting.entries.firstOrNull { it.name == name } } ?: defaults.theme,
                dynamicColor = values[1] as Boolean,
                highContrast = values[2] as Boolean,
                biometricLockEnabled = values[3] as Boolean,
                lockTimeoutSeconds = (values[4] as Long?)?.toInt() ?: defaults.lockTimeoutSeconds,
                retention = RetentionPolicy((values[5] as Long?)?.toInt()?.takeIf { it > 0 }),
                reminders = values[6] as Boolean,
                hideAmounts = values[7] as Boolean,
                onboardingChecklistDismissed = values[8] as Boolean,
                homeWelcomeDismissed = values[9] as Boolean,
                hasChildrenDeclared = values[10] as Boolean,
                careerSummaryGuideDismissed = values[11] as Boolean,
                easyReading = values[12] as Boolean,
                assistantMascotEnabled = values[13] as Boolean,
                paymentReminderMinuteOfDay = (values[14] as Long?)?.toInt()
                    ?.coerceIn(0, AppSettings.MinutesPerDay - 1)
                    ?: defaults.paymentReminderMinuteOfDay,
                palette = (values[15] as String?)?.let { name -> ThemePalette.entries.firstOrNull { it.name == name } }
                    ?: defaults.palette,
                ignoredPendingKeys = decodeKeySet(values[16] as String?),
                textScale = decodeScale(values[17] as String?, AppSettings.MinTextScale, AppSettings.MaxTextScale, defaults.textScale),
                uiScale = decodeScale(values[18] as String?, AppSettings.MinUiScale, AppSettings.MaxUiScale, defaults.uiScale),
            )
        }.distinctUntilChanged()
    }

    override suspend fun update(transform: (AppSettings) -> AppSettings): Outcome<Unit> = guardedStorage {
        val defaults = AppSettings()
        val current = AppSettings(
            theme = preferences.getString(Theme)?.let { name -> ThemeSetting.entries.firstOrNull { it.name == name } } ?: ThemeSetting.LIGHT,
            dynamicColor = preferences.getBoolean(Dynamic, defaults.dynamicColor),
            highContrast = preferences.getBoolean(HighContrast, defaults.highContrast),
            biometricLockEnabled = preferences.getBoolean(Lock, defaults.biometricLockEnabled),
            lockTimeoutSeconds = preferences.getLong(LockTimeout)?.toInt() ?: defaults.lockTimeoutSeconds,
            retention = RetentionPolicy(preferences.getLong(Retention)?.toInt()?.takeIf { it > 0 }),
            reminders = preferences.getBoolean(Reminders, defaults.reminders),
            hideAmounts = preferences.getBoolean(HideAmounts, defaults.hideAmounts),
            onboardingChecklistDismissed = preferences.getBoolean(ChecklistDismissed, defaults.onboardingChecklistDismissed),
            homeWelcomeDismissed = preferences.getBoolean(HomeWelcomeDismissed, defaults.homeWelcomeDismissed),
            hasChildrenDeclared = preferences.getBoolean(HasChildrenDeclared, defaults.hasChildrenDeclared),
            careerSummaryGuideDismissed = preferences.getBoolean(
                CareerSummaryGuideDismissed,
                defaults.careerSummaryGuideDismissed,
            ),
            easyReading = preferences.getBoolean(EasyReading, defaults.easyReading),
            assistantMascotEnabled = preferences.getBoolean(AssistantMascot, defaults.assistantMascotEnabled),
            paymentReminderMinuteOfDay = preferences.getLong(PaymentReminderTime)?.toInt()
                ?.coerceIn(0, AppSettings.MinutesPerDay - 1)
                ?: defaults.paymentReminderMinuteOfDay,
            palette = preferences.getString(Palette)?.let { name -> ThemePalette.entries.firstOrNull { it.name == name } }
                ?: defaults.palette,
            ignoredPendingKeys = decodeKeySet(preferences.getString(IgnoredPendingKeys)),
            textScale = decodeScale(preferences.getString(TextScale), AppSettings.MinTextScale, AppSettings.MaxTextScale, defaults.textScale),
            uiScale = decodeScale(preferences.getString(UiScale), AppSettings.MinUiScale, AppSettings.MaxUiScale, defaults.uiScale),
        )
        val next = transform(current)
        if (next == current) return@guardedStorage
        preferences.putStrings(
            mapOf(
                Theme to next.theme.name,
                Dynamic to next.dynamicColor.toString(),
                HighContrast to next.highContrast.toString(),
                Lock to next.biometricLockEnabled.toString(),
                LockTimeout to next.lockTimeoutSeconds.toString(),
                Retention to (next.retention.years ?: 0).toString(),
                Reminders to next.reminders.toString(),
                HideAmounts to next.hideAmounts.toString(),
                ChecklistDismissed to next.onboardingChecklistDismissed.toString(),
                HomeWelcomeDismissed to next.homeWelcomeDismissed.toString(),
                HasChildrenDeclared to next.hasChildrenDeclared.toString(),
                CareerSummaryGuideDismissed to next.careerSummaryGuideDismissed.toString(),
                EasyReading to next.easyReading.toString(),
                AssistantMascot to next.assistantMascotEnabled.toString(),
                PaymentReminderTime to next.paymentReminderMinuteOfDay.coerceIn(0, AppSettings.MinutesPerDay - 1).toString(),
                Palette to next.palette.name,
                IgnoredPendingKeys to next.ignoredPendingKeys.sorted().joinToString("\n"),
                TextScale to next.textScale.coerceIn(AppSettings.MinTextScale, AppSettings.MaxTextScale).toString(),
                UiScale to next.uiScale.coerceIn(AppSettings.MinUiScale, AppSettings.MaxUiScale).toString(),
            ),
        )
    }

    private fun decodeKeySet(raw: String?): Set<String> =
        raw?.split('\n')?.map { it.trim() }?.filter { it.isNotEmpty() }?.toSet() ?: emptySet()

    private fun decodeScale(raw: String?, min: Float, max: Float, default: Float): Float =
        raw?.toFloatOrNull()?.takeIf { it.isFinite() }?.coerceIn(min, max) ?: default

    private companion object {
        const val Theme = "settings.theme"
        const val Dynamic = "settings.dynamic_color"
        const val HighContrast = "settings.high_contrast"
        const val Lock = "settings.biometric_lock"
        const val LockTimeout = "settings.lock_timeout"
        const val Retention = "settings.retention_years"
        const val Reminders = "settings.reminders"
        const val HideAmounts = "settings.hide_amounts"
        const val ChecklistDismissed = "settings.onboarding_checklist_dismissed"
        const val HomeWelcomeDismissed = "settings.home_welcome_dismissed"
        const val HasChildrenDeclared = "settings.has_children_declared"
        const val CareerSummaryGuideDismissed = "settings.career_summary_guide_dismissed"
        const val EasyReading = "settings.easy_reading"
        const val AssistantMascot = "settings.assistant_mascot"
        const val PaymentReminderTime = "settings.payment_reminder_minute"
        const val Palette = "settings.palette"
        const val IgnoredPendingKeys = "settings.ignored_pending_keys"
        const val TextScale = "settings.text_scale"
        const val UiScale = "settings.ui_scale"
    }
}
