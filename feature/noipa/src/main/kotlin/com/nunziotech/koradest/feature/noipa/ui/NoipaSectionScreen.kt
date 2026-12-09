package com.nunziotech.koradest.feature.noipa.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.component.EmptyState
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.GlassBadge
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.appear
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.feature.noipa.NoipaEvent
import com.nunziotech.koradest.feature.noipa.NoipaSection
import com.nunziotech.koradest.feature.noipa.NoipaUiState
import com.nunziotech.koradest.feature.noipa.R
import com.nunziotech.koradest.feature.noipa.installments.installmentsSectionContent

internal data class SectionStyle(
    val icon: ImageVector,
    val accent: Accent,
    @StringRes val title: Int,
    @StringRes val description: Int,
    val gradient: List<Color>,
)

internal fun NoipaSection.style(): SectionStyle = when (this) {
    NoipaSection.PAYSLIPS -> SectionStyle(
        Icons.AutoMirrored.Filled.ReceiptLong, Accent.PRIMARY, R.string.noipa_payslips, R.string.noipa_payslips_hint,
        Gradients.Emerald,
    )
    NoipaSection.PAYMENTS -> SectionStyle(
        Icons.Filled.Payments, Accent.SECONDARY, R.string.noipa_payments, R.string.noipa_payments_hint,
        Gradients.Ocean,
    )
    NoipaSection.INSTALLMENTS -> SectionStyle(
        Icons.Filled.EventRepeat, Accent.TERTIARY, R.string.noipa_installments, R.string.noipa_installments_hint,
        Gradients.Sunset,
    )
    NoipaSection.SALARY -> SectionStyle(
        Icons.Filled.DonutLarge, Accent.TERTIARY, R.string.noipa_salary_title, R.string.noipa_salary_hint,
        Gradients.Violet,
    )
    NoipaSection.CERTIFICATES -> SectionStyle(
        Icons.Filled.Description, Accent.PRIMARY, R.string.noipa_certificates, R.string.noipa_certificates_hint,
        Gradients.Sunset,
    )
    NoipaSection.CONTRACTS -> SectionStyle(
        Icons.Filled.School, Accent.SECONDARY, R.string.noipa_contracts, R.string.noipa_contracts_hint,
        Gradients.Berry,
    )
    NoipaSection.SEVERANCE -> SectionStyle(
        Icons.Filled.Savings, Accent.TERTIARY, R.string.noipa_severance, R.string.noipa_severance_hint,
        Gradients.Forest,
    )
    NoipaSection.PERSONAL -> SectionStyle(
        Icons.Filled.Person, Accent.NEUTRAL, R.string.noipa_personal, R.string.noipa_personal_hint,
        Gradients.Slate,
    )
}

@Composable
internal fun NoipaSectionScreen(
    section: NoipaSection,
    state: NoipaUiState,
    snackbar: SnackbarHostState,
    onEvent: (NoipaEvent) -> Unit,
) {
    val style = section.style()
    val sync = state.syncProgress
    val loadingThisSection = section.isSyncing(sync)
    var choice by rememberSaveable(section) { mutableIntStateOf(0) }
    val content: LazyListScope.() -> Unit = when (section) {
        NoipaSection.PAYSLIPS -> payslipsContent(state, choice, { choice = it }, onEvent)
        NoipaSection.PAYMENTS -> paymentsContent(state, choice, { choice = it }, onEvent)
        NoipaSection.INSTALLMENTS -> installmentsSectionContent(state, choice, { choice = it }, onEvent)
        NoipaSection.SALARY -> salaryContent(state, choice, { choice = it }, onEvent)
        NoipaSection.CERTIFICATES -> certificatesContent(state, onEvent)
        NoipaSection.CONTRACTS -> contractsContent(state, onEvent)
        NoipaSection.SEVERANCE -> severanceContent(state, onEvent)
        NoipaSection.PERSONAL -> personalContent(state, onEvent)
    }
    ScreenScaffold(
        title = stringResource(style.title),
        onBack = { onEvent(NoipaEvent.SectionSelected(null)) },
        snackbarHostState = snackbar,
    ) { padding ->
        ResponsiveDetailContainer(modifier = Modifier.padding(padding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                item(key = "banner") { SectionBanner(style) }
                if (loadingThisSection) {
                    item(key = "section-loading") {
                        com.nunziotech.koradest.core.designsystem.rich.SectionLoadingCard(
                            title = stringResource(R.string.noipa_section_loading_title),
                            detail = stringResource(R.string.noipa_section_loading_detail, stringResource(style.title)),
                        )
                    }
                }
                content()
            }
        }
    }
}

private fun NoipaSection.isSyncing(progress: com.nunziotech.koradest.core.model.NoipaSyncProgress): Boolean = when (this) {
    NoipaSection.PAYSLIPS -> progress.isLoadingPayslips
    NoipaSection.PAYMENTS, NoipaSection.INSTALLMENTS -> progress.isLoadingPayments
    NoipaSection.CONTRACTS -> progress.isLoadingContracts
    NoipaSection.SALARY, NoipaSection.CERTIFICATES, NoipaSection.SEVERANCE -> progress.isLoadingDocumentsAndHistory
    NoipaSection.PERSONAL -> progress.isLoadingProfile
}

@Composable
private fun SectionBanner(style: SectionStyle) {
    GradientCard(colors = style.gradient, modifier = Modifier.appear(0), watermark = style.icon) {
        Row(
            modifier = Modifier.padding(Spacing.S),
            horizontalArrangement = Arrangement.spacedBy(Spacing.M),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassBadge(style.icon)
            Text(
                text = stringResource(style.description),
                style = MaterialTheme.typography.titleMedium,
                color = OnGradient,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

internal fun LazyListScope.emptySection(section: NoipaSection) {
    item(key = "empty") {
        val sync = com.nunziotech.koradest.core.designsystem.rich.LocalNoipaSyncProgress.current
        if (!section.isSyncing(sync)) {
            EmptyState(
                icon = section.style().icon,
                title = stringResource(R.string.noipa_section_empty),
                message = stringResource(R.string.noipa_section_empty_message),
            )
        }
    }
}
