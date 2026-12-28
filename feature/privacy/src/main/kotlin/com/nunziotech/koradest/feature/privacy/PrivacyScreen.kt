package com.nunziotech.koradest.feature.privacy

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoDelete
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.ToggleOn
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.ChoiceField
import com.nunziotech.koradest.core.designsystem.component.ConfirmDialog
import com.nunziotech.koradest.core.designsystem.component.LoadingState
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.GlassBadge
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.GroupTitle
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.appear
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.AppSettings
import com.nunziotech.koradest.core.model.ConsentType
import com.nunziotech.koradest.core.model.RetentionPolicy
import com.nunziotech.koradest.core.model.ThemePalette
import com.nunziotech.koradest.core.model.ThemeSetting

private const val HomeKey = "home"

internal enum class SettingsPage(
    @StringRes val title: Int,
    @StringRes val hint: Int,
    val icon: ImageVector,
    val colors: List<Color>,
    val document: LegalDocument? = null,
) {
    GAMES(R.string.settings_games, R.string.settings_games_hint, Icons.Filled.SportsEsports, Gradients.Violet),
    SECURITY(R.string.settings_security, R.string.settings_security_hint, Icons.Filled.Lock, Gradients.Emerald),
    APPEARANCE(R.string.settings_appearance, R.string.settings_appearance_hint, Icons.Filled.Palette, Gradients.Berry),
    PERMISSIONS(
        R.string.settings_permissions, R.string.settings_permissions_hint, Icons.Filled.NotificationsActive,
        Gradients.Ocean,
    ),
    CONSENTS(R.string.settings_consents, R.string.settings_consents_hint, Icons.Filled.ToggleOn, Gradients.Ocean),
    DATA(R.string.legal_data_title, R.string.legal_data_subtitle, Icons.Filled.Storage, Gradients.Berry, LegalDocument.DATA),
    RIGHTS(R.string.legal_rights_title, R.string.legal_rights_subtitle, Icons.Filled.Gavel, Gradients.Violet, LegalDocument.RIGHTS),
    RETENTION(R.string.settings_retention, R.string.settings_retention_hint, Icons.Filled.AutoDelete, Gradients.Sunset),
    EXPORT(R.string.settings_export, R.string.settings_export_hint, Icons.Filled.Download, Gradients.Forest),
    AUDIT(R.string.settings_audit, R.string.settings_audit_hint, Icons.Filled.History, Gradients.Slate),
    ERASURE(R.string.settings_erasure, R.string.settings_erasure_hint, Icons.Filled.DeleteForever, Gradients.Sunset),
    IGNORED_PAYMENTS(
        R.string.settings_ignored_payments, R.string.settings_ignored_payments_hint, Icons.Filled.VisibilityOff,
        Gradients.Slate,
    ),
    BUDGET_RESET(
        R.string.settings_budget_reset, R.string.settings_budget_reset_hint, Icons.Filled.RestartAlt,
        Gradients.Berry,
    ),
    PRIVACY(R.string.legal_privacy_title, R.string.legal_privacy_subtitle, Icons.Filled.Policy, Gradients.Ocean, LegalDocument.PRIVACY),
    TERMS(R.string.legal_terms_title, R.string.legal_terms_subtitle, Icons.Filled.Description, Gradients.Slate, LegalDocument.TERMS),
    COOKIES(R.string.legal_cookies_title, R.string.legal_cookies_subtitle, Icons.Filled.Cookie, Gradients.Sunset, LegalDocument.COOKIES),
    PROTECTION(R.string.legal_security_title, R.string.legal_security_subtitle, Icons.Filled.Security, Gradients.Emerald, LegalDocument.SECURITY),
    LICENCES(R.string.settings_licenses, R.string.settings_licenses_hint, Icons.Filled.Code, Gradients.Violet),
    PUSH_DIAGNOSTICS(
        R.string.settings_push_diag, R.string.settings_push_diag_hint, Icons.Filled.BugReport, Gradients.Slate,
    ),
    ABOUT(R.string.settings_about, R.string.settings_about_hint, Icons.Filled.Info, Gradients.Emerald),
}

private val Groups = listOf(
    R.string.settings_group_app to listOf(
        SettingsPage.SECURITY, SettingsPage.PERMISSIONS, SettingsPage.APPEARANCE, SettingsPage.GAMES,
        SettingsPage.IGNORED_PAYMENTS,
    ),
    R.string.settings_group_privacy to listOf(
        SettingsPage.CONSENTS, SettingsPage.DATA, SettingsPage.RIGHTS, SettingsPage.RETENTION, SettingsPage.EXPORT,
        SettingsPage.AUDIT, SettingsPage.BUDGET_RESET, SettingsPage.ERASURE,
    ),
    R.string.settings_group_legal to listOf(
        SettingsPage.PRIVACY, SettingsPage.TERMS, SettingsPage.COOKIES, SettingsPage.PROTECTION,
        SettingsPage.LICENCES, SettingsPage.ABOUT,
    ),
    R.string.settings_group_advanced to listOf(SettingsPage.PUSH_DIAGNOSTICS),
)

@Composable
fun PrivacyRoute(
    biometricAvailable: Boolean,
    onErased: () -> Unit,
    modifier: Modifier = Modifier,
    appVersion: String = "",
    gamesSettings: @Composable () -> Unit = {},
    settingsViewModel: PrivacySettingsViewModel = hiltViewModel(),
) {
    var open by rememberSaveable { mutableStateOf<SettingsPage?>(null) }
    val page = open
    if (page != null) BackHandler { open = null }
    if (page == SettingsPage.AUDIT) {
        AuditRoute(onBack = { open = null }, modifier = modifier)
        return
    }
    val state by settingsViewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val failure = state.failure?.message()
    LaunchedEffect(state.failure) {
        if (failure != null) {
            snackbar.showSnackbar(failure)
            settingsViewModel.onEvent(PrivacySettingsEvent.FailureShown)
        }
    }
    val context = LocalContext.current
    val version = remember(appVersion, context.packageName) {
        appVersion.ifBlank { resolveInstalledVersion(context) }
    }
    val saved = rememberSaveableStateHolder()
    ScreenScaffold(
        title = stringResource(page?.title ?: R.string.settings_title),
        modifier = modifier,
        onBack = page?.let { { open = null } },
        snackbarHostState = snackbar,
    ) { padding ->
        if (state.loading) {
            LoadingState(Modifier.padding(padding))
        } else {
            saved.SaveableStateProvider(page?.name ?: HomeKey) {
                Box(modifier = Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    LazyColumn(
                        modifier = Modifier.widthIn(max = Dimensions.ContentMaxWidth),
                        contentPadding = PaddingValues(Spacing.M),
                        verticalArrangement = Arrangement.spacedBy(Spacing.S),
                    ) {
                        val document = page?.document
                        when {
                            page == null -> settingsHome(version) { open = it }
                            document != null -> legalDocument(document)
                            page == SettingsPage.LICENCES -> licencesPage()
                            page == SettingsPage.ABOUT -> aboutPage(version)
                            else -> item(key = page.name) {
                                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                                    when (page) {
                                        SettingsPage.SECURITY ->
                                            SecuritySection(state.settings, biometricAvailable, settingsViewModel::onEvent)
                                        SettingsPage.APPEARANCE ->
                                            AppearanceSection(state.settings, settingsViewModel::onEvent)
                                        SettingsPage.PERMISSIONS -> PermissionsPage(
                                            reminders = state.settings.reminders,
                                            paymentReminderMinuteOfDay = state.settings.paymentReminderMinuteOfDay,
                                            onPaymentReminderTime = {
                                                settingsViewModel.onEvent(PrivacySettingsEvent.PaymentReminderTimeChanged(it))
                                            },
                                            onReminders = {
                                                settingsViewModel.onEvent(PrivacySettingsEvent.RemindersChanged(it))
                                            },
                                        )
                                        SettingsPage.CONSENTS -> ConsentSection(state, settingsViewModel::onEvent)
                                        SettingsPage.RETENTION ->
                                            RetentionSection(state.settings, settingsViewModel::onEvent)
                                        SettingsPage.EXPORT -> {
                                            ExportSection()
                                            RestoreSection()
                                        }
                                        SettingsPage.GAMES -> gamesSettings()
                                        SettingsPage.IGNORED_PAYMENTS -> IgnoredPaymentsSection(
                                            ignoredKeys = state.settings.ignoredPendingKeys,
                                            onEvent = settingsViewModel::onEvent,
                                        )
                                        SettingsPage.BUDGET_RESET -> BudgetResetSection()
                                        SettingsPage.ERASURE -> ErasureSection(onErased = onErased)
                                        SettingsPage.PUSH_DIAGNOSTICS -> PushDiagnosticsSection()
                                        else -> Unit
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    state.pendingRevoke?.let { type ->
        ConfirmDialog(
            title = stringResource(R.string.revoke_title),
            message = stringResource(if (type == ConsentType.HEALTH_DATA) R.string.revoke_health_message else R.string.revoke_payroll_message),
            confirmLabel = stringResource(R.string.revoke_confirm),
            onConfirm = { settingsViewModel.onEvent(PrivacySettingsEvent.RevokeConfirmed) },
            onDismiss = { settingsViewModel.onEvent(PrivacySettingsEvent.RevokeDismissed) },
        )
    }
}

private fun LazyListScope.settingsHome(version: String, onOpen: (SettingsPage) -> Unit) {
    item(key = "hero") {
        GradientCard(colors = Gradients.Hero, modifier = Modifier.appear(0), watermark = Icons.Filled.Security) {
            Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                GlassBadge(Icons.Filled.Security)
                Text(
                    stringResource(R.string.settings_hero_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = OnGradient,
                )
                Text(
                    stringResource(R.string.settings_hero_message),
                    style = MaterialTheme.typography.bodyLarge,
                    color = OnGradient,
                )
            }
        }
    }
    Groups.forEach { (title, pages) ->
        item(key = "group-$title") { GroupTitle(stringResource(title), Modifier.semantics { heading() }) }
        items(pages.size, key = { pages[it].name }) { index -> SettingsRow(pages[index], version, onOpen) }
    }
}

@Composable
private fun SettingsRow(page: SettingsPage, version: String, onOpen: (SettingsPage) -> Unit) {
    val hint = stringResource(page.hint)
    val subtitle = if (page == SettingsPage.ABOUT && version.isNotBlank()) "$hint · v$version" else hint
    ListRow(
        icon = page.icon,
        accent = Accent.PRIMARY,
        title = stringResource(page.title),
        subtitle = subtitle,
        leading = {
            Box(
                modifier = Modifier.size(48.dp).background(Brush.linearGradient(page.colors), MaterialTheme.shapes.large),
                contentAlignment = Alignment.Center,
            ) { Icon(page.icon, contentDescription = null, tint = OnGradient) }
        },
        onClick = { onOpen(page) },
        trailing = { Icon(Icons.Filled.ChevronRight, contentDescription = null) },
    )
}

@Composable
private fun ConsentSection(state: PrivacySettingsUiState, onEvent: (PrivacySettingsEvent) -> Unit) {
    ConsentSwitch(
        title = stringResource(R.string.consent_payroll_title),
        description = stringResource(R.string.consent_payroll_description),
        checked = state.payrollConsent,
        onCheckedChange = { onEvent(PrivacySettingsEvent.ConsentChanged(ConsentType.PAYROLL_SYNC, it)) },
    )
    ConsentSwitch(
        title = stringResource(R.string.consent_health_title),
        description = stringResource(R.string.consent_health_description),
        checked = state.healthConsent,
        onCheckedChange = { onEvent(PrivacySettingsEvent.ConsentChanged(ConsentType.HEALTH_DATA, it)) },
    )
}

@Composable
private fun SecuritySection(settings: AppSettings, biometricAvailable: Boolean, onEvent: (PrivacySettingsEvent) -> Unit) {
    ConsentSwitch(
        title = stringResource(R.string.lock_title),
        description = stringResource(R.string.lock_description),
        checked = settings.biometricLockEnabled,
        onCheckedChange = { onEvent(PrivacySettingsEvent.BiometricLockChanged(it)) },
    )
    if (!biometricAvailable) {
        Text(
            text = stringResource(R.string.lock_unavailable),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(horizontal = Spacing.M),
        )
    }
    ChoiceField(
        value = settings.lockTimeoutSeconds,
        options = AppSettings.AllowedLockTimeouts,
        optionLabel = { stringResource(lockTimeoutLabel(it)) },
        onSelect = { onEvent(PrivacySettingsEvent.LockTimeoutSelected(it)) },
        label = stringResource(R.string.lock_timeout),
    )
    ConsentSwitch(
        title = stringResource(R.string.privacy_hide_amounts_title),
        description = stringResource(R.string.privacy_hide_amounts_description),
        checked = settings.hideAmounts,
        onCheckedChange = { onEvent(PrivacySettingsEvent.HideAmountsChanged(it)) },
    )
}

@Composable
private fun AppearanceSection(settings: AppSettings, onEvent: (PrivacySettingsEvent) -> Unit) {
    ConsentSwitch(
        title = "Assistente Kora (gufo consulente)",
        description = "Mostra la mascotte animata che ti aiuta con consigli rapidi in tutte le schermate.",
        checked = settings.assistantMascotEnabled,
        onCheckedChange = { onEvent(PrivacySettingsEvent.AssistantMascotChanged(it)) },
    )
    ConsentSwitch(
        title = stringResource(R.string.appearance_easy_reading),
        description = stringResource(R.string.appearance_easy_reading_description),
        checked = settings.easyReading,
        onCheckedChange = { onEvent(PrivacySettingsEvent.EasyReadingChanged(it)) },
    )
    DisplayScaleControls(settings = settings, onEvent = onEvent)
    ChoiceField(
        value = settings.theme,
        options = ThemeSetting.entries,
        optionLabel = { stringResource(themeLabel(it)) },
        onSelect = { onEvent(PrivacySettingsEvent.ThemeSelected(it)) },
        label = stringResource(R.string.appearance_theme),
    )
    ChoiceField(
        value = settings.palette,
        options = ThemePalette.entries,
        optionLabel = { stringResource(paletteLabel(it)) },
        onSelect = { onEvent(PrivacySettingsEvent.PaletteSelected(it)) },
        label = stringResource(R.string.appearance_palette),
    )
    Text(
        text = stringResource(R.string.appearance_palette_description),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = Spacing.M),
    )
    ConsentSwitch(
        title = stringResource(R.string.appearance_dynamic),
        description = stringResource(R.string.appearance_dynamic_description),
        checked = settings.dynamicColor,
        onCheckedChange = { onEvent(PrivacySettingsEvent.DynamicColorChanged(it)) },
    )
    ConsentSwitch(
        title = stringResource(R.string.appearance_contrast),
        description = stringResource(R.string.appearance_contrast_description),
        checked = settings.highContrast,
        onCheckedChange = { onEvent(PrivacySettingsEvent.HighContrastChanged(it)) },
    )
}

@Composable
private fun DisplayScaleControls(
    settings: AppSettings,
    onEvent: (PrivacySettingsEvent) -> Unit,
) {
    val textPercent = kotlin.math.round(settings.textScale * 100f).toInt()
    val uiPercent = kotlin.math.round(settings.uiScale * 100f).toInt()
    val textPresets = listOf(0.85f, 1.0f, 1.15f, 1.30f, 1.50f)
    val uiPresets = listOf(0.85f, 0.92f, 1.0f, 1.10f, 1.25f)

    androidx.compose.material3.Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.M, vertical = Spacing.Xs),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            Text(
                text = stringResource(R.string.appearance_scale_preview_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
            GradientCard(
                colors = Gradients.Ocean,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(Spacing.M),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                ) {
                    Text(
                        text = stringResource(R.string.appearance_scale_preview_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = OnGradient,
                        maxLines = 2,
                    )
                    com.nunziotech.koradest.core.designsystem.theme.FittedSingleLineText(
                        text = stringResource(R.string.appearance_scale_preview_amount),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = OnGradient,
                    )
                    Text(
                        text = stringResource(R.string.appearance_scale_preview_detail),
                        style = MaterialTheme.typography.bodySmall,
                        color = OnGradient.copy(alpha = 0.9f),
                    )
                }
            }

            ScaleSliderBlock(
                title = stringResource(R.string.appearance_text_scale_title),
                description = stringResource(R.string.appearance_text_scale_description, textPercent),
                value = settings.textScale,
                valueRange = AppSettings.MinTextScale..AppSettings.MaxTextScale,
                presets = textPresets,
                onValueChange = { onEvent(PrivacySettingsEvent.TextScaleChanged(it)) },
            )

            ScaleSliderBlock(
                title = stringResource(R.string.appearance_ui_scale_title),
                description = stringResource(R.string.appearance_ui_scale_description, uiPercent),
                value = settings.uiScale,
                valueRange = AppSettings.MinUiScale..AppSettings.MaxUiScale,
                presets = uiPresets,
                onValueChange = { onEvent(PrivacySettingsEvent.UiScaleChanged(it)) },
            )

            if (settings.textScale != AppSettings.DefaultScale || settings.uiScale != AppSettings.DefaultScale) {
                androidx.compose.material3.OutlinedButton(
                    onClick = { onEvent(PrivacySettingsEvent.ResetDisplayScale) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.size(Spacing.Xs))
                    Text(stringResource(R.string.appearance_scale_reset))
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun ScaleSliderBlock(
    title: String,
    description: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    presets: List<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        @Suppress("DEPRECATION")
        androidx.compose.material3.Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = { raw ->
                val snapped = kotlin.math.round(raw * 20f) / 20f
                onValueChange(snapped)
            },
            valueRange = valueRange,
        )
        androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
        ) {
            presets.forEach { preset ->
                val pct = kotlin.math.round(preset * 100f).toInt()
                val selected = kotlin.math.abs(value - preset) < 0.025f
                androidx.compose.material3.FilterChip(
                    selected = selected,
                    onClick = { onValueChange(preset) },
                    label = { Text("$pct%") },
                )
            }
        }
    }
}

@Composable
private fun RetentionSection(settings: AppSettings, onEvent: (PrivacySettingsEvent) -> Unit) {
    Text(
        text = stringResource(R.string.retention_description),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = Spacing.M),
    )
    ChoiceField(
        value = settings.retention.years,
        options = listOf<Int?>(null) + RetentionPolicy.AllowedYears,
        optionLabel = { years -> if (years == null) stringResource(R.string.retention_never) else pluralStringResource(R.plurals.retention_years, years, years) },
        onSelect = { onEvent(PrivacySettingsEvent.RetentionSelected(it)) },
        label = stringResource(R.string.retention_label),
    )
}

private fun lockTimeoutLabel(seconds: Int): Int = when (seconds) {
    0 -> R.string.lock_timeout_immediate
    30 -> R.string.lock_timeout_30s
    60 -> R.string.lock_timeout_1m
    else -> R.string.lock_timeout_5m
}

private fun paletteLabel(palette: ThemePalette): Int = when (palette) {
    ThemePalette.AUTOMATIC -> R.string.appearance_palette_auto
    ThemePalette.AZURE -> R.string.appearance_palette_azure
    ThemePalette.ROSE -> R.string.appearance_palette_rose
    ThemePalette.CLASSIC -> R.string.appearance_palette_classic
}

private fun themeLabel(theme: ThemeSetting): Int = when (theme) {
    ThemeSetting.SYSTEM -> R.string.appearance_theme_system
    ThemeSetting.LIGHT -> R.string.appearance_theme_light
    ThemeSetting.DARK -> R.string.appearance_theme_dark
}

private fun resolveInstalledVersion(context: android.content.Context): String = runCatching {
    val pm = context.packageManager
    val info = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
        pm.getPackageInfo(context.packageName, android.content.pm.PackageManager.PackageInfoFlags.of(0L))
    } else {
        @Suppress("DEPRECATION")
        pm.getPackageInfo(context.packageName, 0)
    }
    info.versionName.orEmpty()
}.getOrDefault("")

