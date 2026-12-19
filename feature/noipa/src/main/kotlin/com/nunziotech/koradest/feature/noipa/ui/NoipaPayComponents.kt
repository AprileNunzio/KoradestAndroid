package com.nunziotech.koradest.feature.noipa.ui

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveOutlinedButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.Bar
import com.nunziotech.koradest.core.designsystem.rich.BarChart
import com.nunziotech.koradest.core.designsystem.rich.GlassBadge
import com.nunziotech.koradest.core.designsystem.rich.GlassPill
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.HiddenAmount
import com.nunziotech.koradest.core.designsystem.rich.IconBadge
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.appear
import com.nunziotech.koradest.core.designsystem.rich.countingCents
import com.nunziotech.koradest.core.designsystem.rich.monthTitle
import com.nunziotech.koradest.core.designsystem.rich.shortMonth
import com.nunziotech.koradest.core.designsystem.theme.FittedSingleLineText
import com.nunziotech.koradest.core.designsystem.theme.ResponsiveRowOrColumn
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.designsystem.theme.isLargeFontScale
import com.nunziotech.koradest.feature.noipa.LoginProvider
import com.nunziotech.koradest.feature.noipa.NoipaAnalysis
import com.nunziotech.koradest.feature.noipa.NoipaEvent
import com.nunziotech.koradest.feature.noipa.NoipaSection
import com.nunziotech.koradest.feature.noipa.NoipaUiState
import com.nunziotech.koradest.feature.noipa.R

private const val ChartMonths = 12

internal fun LazyListScope.payPage(state: NoipaUiState, onEvent: (NoipaEvent) -> Unit) {
    sectionTiles(
        listOf(NoipaSection.PAYSLIPS, NoipaSection.PAYMENTS, NoipaSection.INSTALLMENTS, NoipaSection.SALARY),
        state,
        onEvent,
    )
    if (state.snapshot.payslips.any { it.netCents > 0L }) {
        item(key = "analysis") { AnalysisButton { onEvent(NoipaEvent.AnalysisSelected(NoipaAnalysis.PAY)) } }
        item(key = "stats") { QuickStats(state) }
        if (!state.amountsHidden) item(key = "trend") { Trend(state) }
    }
}

internal fun LazyListScope.sectionTiles(sections: List<NoipaSection>, state: NoipaUiState, onEvent: (NoipaEvent) -> Unit) {
    items(sections.size, key = { sections[it].name }) { index ->
        val section = sections[index]
        SectionTile(section, sectionCount(section, state), Modifier.appear(index)) {
            onEvent(NoipaEvent.SectionSelected(section))
        }
    }
}

@Composable
private fun QuickStats(state: NoipaUiState) {
    val paid = state.snapshot.payslips.filter { it.netCents > 0L }
    val year = paid.maxOfOrNull { it.referenceMonth.year } ?: return
    val ofYear = paid.filter { it.referenceMonth.year == year }
    val total = ofYear.sumOf { it.netCents }
    val average = total / ofYear.map { it.referenceMonth }.distinct().size.coerceAtLeast(1)
    val largeFont = isLargeFontScale()
    ResponsiveRowOrColumn(
        modifier = if (largeFont) Modifier else Modifier.height(IntrinsicSize.Max),
        stack = largeFont,
        horizontalSpacing = Spacing.S,
        verticalSpacing = Spacing.Xs,
        first = { itemModifier ->
            StatCard(
                icon = Icons.Filled.Savings,
                accent = Accent.PRIMARY,
                label = stringResource(R.string.noipa_stat_year, year),
                value = if (state.amountsHidden) HiddenAmount else MoneyFormatter.format(countingCents(total)),
                modifier = (if (largeFont) itemModifier else itemModifier.fillMaxHeight()).appear(1),
            )
        },
        second = { itemModifier ->
            StatCard(
                icon = Icons.Filled.CalendarMonth,
                accent = Accent.TERTIARY,
                label = stringResource(R.string.noipa_stat_average),
                value = if (state.amountsHidden) HiddenAmount else MoneyFormatter.format(countingCents(average)),
                modifier = (if (largeFont) itemModifier else itemModifier.fillMaxHeight()).appear(2),
            )
        },
    )
}

@Composable
private fun StatCard(icon: ImageVector, accent: Accent, label: String, value: String, modifier: Modifier = Modifier) {
    SurfaceCard(modifier = modifier) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            IconBadge(icon, accent)
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FittedSingleLineText(text = value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun Trend(state: NoipaUiState) {
    val bars = remember(state.snapshot.payslips) {
        state.snapshot.payslips
            .filter { it.netCents > 0L }
            .groupBy { it.referenceMonth }
            .toSortedMap()
            .entries.toList()
            .takeLast(ChartMonths)
            .map { (month, entries) -> month to entries.sumOf { it.netCents } }
    }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val current = bars.firstOrNull { it.first.toString() == selected } ?: bars.lastOrNull() ?: return
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Text(stringResource(R.string.noipa_trend), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(R.string.noipa_trend_value, monthTitle(current.first), MoneyFormatter.format(current.second)),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            BarChart(
                bars = bars.map { (month, cents) ->
                    Bar(
                        key = month.toString(),
                        label = shortMonth(month),
                        spoken = stringResource(R.string.noipa_trend_value, monthTitle(month), MoneyFormatter.format(cents)),
                        value = cents,
                    )
                },
                selectedKey = current.first.toString(),
                onSelected = { selected = it },
            )
        }
    }
}

@Composable
private fun SectionTile(section: NoipaSection, count: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val style = section.style()
    GradientCard(colors = style.gradient, modifier = modifier, watermark = style.icon, onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(Spacing.S),
            horizontalArrangement = Arrangement.spacedBy(Spacing.M),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassBadge(style.icon)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                Text(
                    text = stringResource(style.title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = OnGradient,
                )
                Text(
                    text = stringResource(style.description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnGradient,
                )
            }
            if (count > 0) GlassPill(count.toString())
        }
    }
}

private fun sectionCount(section: NoipaSection, state: NoipaUiState): Int = when (section) {
    NoipaSection.PAYSLIPS -> state.snapshot.payslips.size
    NoipaSection.PAYMENTS -> state.derived.payments.size
    NoipaSection.INSTALLMENTS -> state.derived.installmentReports.size
    NoipaSection.SALARY -> state.archive.salaries.size
    NoipaSection.CERTIFICATES -> state.snapshot.certificates.size
    NoipaSection.CONTRACTS -> state.derived.contracts.size
    NoipaSection.SEVERANCE -> state.derived.severance.size
    NoipaSection.PERSONAL -> 0
}

@Composable
internal fun LoginButtons(onSelected: (LoginProvider) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        ExpressiveButton(
            onClick = { onSelected(LoginProvider.SPID) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            Icon(Icons.Filled.Fingerprint, contentDescription = null, modifier = Modifier.padding(end = ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.noipa_sign_in_spid))
        }
        ExpressiveOutlinedButton(
            onClick = { onSelected(LoginProvider.CIE) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) { Text(stringResource(R.string.noipa_sign_in_cie)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LoginChooserSheet(onSelected: (LoginProvider) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.L)
                .padding(bottom = Spacing.Xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Text(
                text = stringResource(R.string.noipa_chooser_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            Text(stringResource(R.string.noipa_chooser_message), style = MaterialTheme.typography.bodyLarge)
            LoginButtons(onSelected)
        }
    }
}
