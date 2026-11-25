package com.nunziotech.koradest

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.designsystem.theme.ThemeMode
import com.nunziotech.koradest.core.designsystem.theme.ThemePreferences
import com.nunziotech.koradest.core.domain.usecase.ObserveSettingsUseCase
import com.nunziotech.koradest.core.model.AppSettings
import com.nunziotech.koradest.core.model.ThemeSetting
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class MainViewModel @Inject constructor(observeSettings: ObserveSettingsUseCase) : ViewModel() {

    val settings: StateFlow<AppSettings> = observeSettings()
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val themePreferences: StateFlow<ThemePreferences> = settings
        .map { it.toThemePreferences() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings().toThemePreferences())
}

internal fun AppSettings.toThemePreferences() = ThemePreferences(
    mode = when (theme) {
        ThemeSetting.SYSTEM -> ThemeMode.SYSTEM
        ThemeSetting.LIGHT -> ThemeMode.LIGHT
        ThemeSetting.DARK -> ThemeMode.DARK
    },
    dynamicColor = dynamicColor,
    highContrast = highContrast,
)
