package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.domain.repository.SettingsRepository
import com.nunziotech.koradest.core.model.AppSettings
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.RetentionPolicy
import com.nunziotech.koradest.core.model.ThemeSetting
import com.nunziotech.koradest.core.security.SecurePreferences
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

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
            )
        }
    }

    override suspend fun update(transform: (AppSettings) -> AppSettings): Outcome<Unit> = guardedStorage {
        val defaults = AppSettings()
        val current = AppSettings(
            theme = preferences.getString(Theme)?.let { name -> ThemeSetting.entries.firstOrNull { it.name == name } } ?: ThemeSetting.SYSTEM,
            dynamicColor = preferences.getBoolean(Dynamic, defaults.dynamicColor),
            highContrast = preferences.getBoolean(HighContrast, defaults.highContrast),
            biometricLockEnabled = preferences.getBoolean(Lock, defaults.biometricLockEnabled),
            lockTimeoutSeconds = preferences.getLong(LockTimeout)?.toInt() ?: defaults.lockTimeoutSeconds,
            retention = RetentionPolicy(preferences.getLong(Retention)?.toInt()?.takeIf { it > 0 }),
            reminders = preferences.getBoolean(Reminders, defaults.reminders),
            hideAmounts = preferences.getBoolean(HideAmounts, defaults.hideAmounts),
        )
        val next = transform(current)
        preferences.putString(Theme, next.theme.name)
        preferences.putBoolean(Dynamic, next.dynamicColor)
        preferences.putBoolean(HighContrast, next.highContrast)
        preferences.putBoolean(Lock, next.biometricLockEnabled)
        preferences.putLong(LockTimeout, next.lockTimeoutSeconds.toLong())
        preferences.putLong(Retention, (next.retention.years ?: 0).toLong())
        preferences.putBoolean(Reminders, next.reminders)
        preferences.putBoolean(HideAmounts, next.hideAmounts)
    }

    private companion object {
        const val Theme = "settings.theme"
        const val Dynamic = "settings.dynamic_color"
        const val HighContrast = "settings.high_contrast"
        const val Lock = "settings.biometric_lock"
        const val LockTimeout = "settings.lock_timeout"
        const val Retention = "settings.retention_years"
        const val Reminders = "settings.reminders"
        const val HideAmounts = "settings.hide_amounts"
    }
}
