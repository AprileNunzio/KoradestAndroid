package com.nunziotech.koradest.feature.servizi.career.summary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.WorkHistory
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.GlassPill
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.Stat
import com.nunziotech.koradest.core.designsystem.rich.StatGrid
import com.nunziotech.koradest.core.designsystem.rich.appear
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.feature.servizi.R
import com.nunziotech.koradest.feature.servizi.career.ActionButton
import com.nunziotech.koradest.feature.servizi.career.CareerChecklistCard
import com.nunziotech.koradest.feature.servizi.career.CareerEvent
import com.nunziotech.koradest.feature.servizi.career.CareerTab
import com.nunziotech.koradest.feature.servizi.career.CareerUiState
import com.nunziotech.koradest.feature.servizi.career.HeroBigText
import com.nunziotech.koradest.feature.servizi.career.HeroBodyText
import com.nunziotech.koradest.feature.servizi.career.HeroHeader
import com.nunziotech.koradest.feature.servizi.career.TeacherSummaryCard
import com.nunziotech.koradest.feature.servizi.career.contractLabel
import com.nunziotech.koradest.feature.servizi.career.durationText
import com.nunziotech.koradest.feature.servizi.career.sectionTitle
import com.nunziotech.koradest.feature.servizi.career.shortCode
import com.nunziotech.koradest.module.scoring.CareerApplications
import com.nunziotech.koradest.module.scoring.CareerEngine

internal fun LazyListScope.summaryPage(
    state: CareerUiState,
    onEvent: (CareerEvent) -> Unit,
    onExportPdf: () -> Unit,
) {
    val servedPieces = state.scoring.services.filter { it.isClassified }.flatMap {
        CareerEngine.pieces(it.start, minOf(it.end, state.today), emptyList())
    }
    val totalServedDays = CareerEngine.merge(servedPieces).sumOf(CareerEngine::commercialDays)

    item(key = "life-hero") {
        CareerLifeHeroCard(state = state, totalServedDays = totalServedDays)
    }

    if (state.complianceIssues.isNotEmpty()) {
        item(key = "compliance-issues") {
            com.nunziotech.koradest.core.designsystem.rich.ComplianceIssuesCard(
                issues = state.complianceIssues,
            )
        }
    }

    if (state.milestones24Months.isNotEmpty()) {
        item(key = "milestones-24m") {
            Milestones24MonthsCard(milestones = state.milestones24Months)
        }
    }

    if (state.inService) {
        state.entitlements?.let { entitlements ->
            item(key = "entitlements") {
                ContractEntitlementsCard(
                    summary = entitlements,
                    onToggleChildren = { onEvent(CareerEvent.HasChildrenToggled(it)) },
                )
            }
        }
    }

    sectionTitle("numbers-title", R.string.career_numbers, R.string.career_numbers_help_body, R.string.career_numbers_help_why)
    item(key = "numbers") {
        StatGrid(
            listOf(
                Stat(stringResource(R.string.career_total_service), durationText(totalServedDays)),
                Stat(stringResource(R.string.career_unpaid), durationText(state.unpaidDays)),
                Stat(stringResource(R.string.career_contracts), state.scoring.services.size.toString()),
                Stat(
                    stringResource(R.string.career_planned_contracts),
                    state.scoring.services.count { it.end.isAfter(state.today) }.toString(),
                ),
                Stat(stringResource(R.string.career_titles_count), state.scoring.titles.size.toString()),
                Stat(stringResource(R.string.career_planned_absences), state.plannedAbsences.toString()),
            ),
        )
    }

    state.checklist?.let { status ->
        item(key = "checklist") { CareerChecklistCard(status) }
    }
    state.teacherSummary?.let { teacher ->
        item(key = "teacher") { TeacherSummaryCard(teacher) }
    }

    val hasResolvedGrade = CareerApplications.resolvedAccessGrade(state.scoring, state.effectiveTarget) != null
    val missing = buildList {
        if (state.scoring.applications.isEmpty()) add(R.string.career_missing_applications to CareerTab.APPLICATIONS)
        if (state.scoring.services.isEmpty()) add(R.string.career_missing_services to CareerTab.SERVICES)
        if (!hasResolvedGrade) add(R.string.career_missing_diploma_grade to CareerTab.TITLES)
        if (state.scoring.titles.isEmpty()) add(R.string.career_missing_titles to CareerTab.TITLES)
    }
    if (missing.isNotEmpty()) {
        sectionTitle("missing-title", R.string.career_missing, R.string.career_missing_help_body, R.string.career_missing_help_why)
        items(missing.size, key = { "missing-$it" }) { index ->
            ListRow(
                icon = Icons.Filled.Info,
                accent = Accent.TERTIARY,
                title = stringResource(missing[index].first),
                onClick = { onEvent(CareerEvent.TabSelected(missing[index].second)) },
            )
        }
    }

    if (state.importable.isNotEmpty()) {
        item(key = "import") {
            ActionButton(
                pluralStringResource(R.plurals.career_import_offer, state.importable.size, state.importable.size),
                Icons.Filled.CloudDownload,
            ) { onEvent(CareerEvent.ImportToggled(true)) }
        }
    }
    item(key = "export-pdf") {
        ActionButton(
            stringResource(R.string.career_export_pdf),
            Icons.Filled.CloudDownload,
            onExportPdf,
        )
    }
    item(key = "disclaimer") { Explanation(stringResource(R.string.career_disclaimer)) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CareerLifeHeroCard(state: CareerUiState, totalServedDays: Int) {
    val current = state.currentService
    val activeCurrent = current?.takeIf { it.isRunning(state.today) }
    val latestApp = state.latestApplication
    GradientCard(
        colors = if (activeCurrent != null) Gradients.Forest else Gradients.Ocean,
        modifier = Modifier.appear(0),
        watermark = Icons.Filled.WorkHistory,
    ) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            HeroHeader(Icons.Filled.WorkHistory, stringResource(R.string.career_life_summary_title))
            HeroBigText(durationText(totalServedDays))
            if (activeCurrent != null) {
                val contractText = activeCurrent.contract?.let { stringResource(contractLabel(it)) }
                val schoolLine = listOfNotNull(
                    activeCurrent.schoolName.takeIf { it.isNotBlank() },
                    contractText,
                ).joinToString(" · ")
                if (schoolLine.isNotBlank()) {
                    HeroBodyText(schoolLine)
                }
            } else if (state.scoring.services.isNotEmpty()) {
                HeroBodyText(stringResource(R.string.career_life_summary_not_in_service))
            } else {
                HeroBodyText(stringResource(R.string.career_life_summary_empty))
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
            ) {
                if (activeCurrent != null) {
                    GlassPill("${shortDate(activeCurrent.start)} → ${shortDate(activeCurrent.end)}")
                }
                if (latestApp != null) {
                    val profilesSuffix = latestApp.profiles
                        .sortedBy { it.ordinal }
                        .joinToString(", ") { it.shortCode() }
                        .takeIf { it.isNotBlank() }
                        ?.let { " · $it" }
                        .orEmpty()
                    GlassPill(stringResource(R.string.career_latest_app_pill, latestApp.title + profilesSuffix))
                }
            }
        }
    }
}
