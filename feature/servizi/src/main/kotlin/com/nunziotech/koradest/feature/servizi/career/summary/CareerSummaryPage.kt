package com.nunziotech.koradest.feature.servizi.career.summary

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.Stat
import com.nunziotech.koradest.core.designsystem.rich.StatGrid
import com.nunziotech.koradest.feature.servizi.R
import com.nunziotech.koradest.feature.servizi.career.ActionButton
import com.nunziotech.koradest.feature.servizi.career.CareerChecklistCard
import com.nunziotech.koradest.feature.servizi.career.CareerEvent
import com.nunziotech.koradest.feature.servizi.career.CareerTab
import com.nunziotech.koradest.feature.servizi.career.CareerUiState
import com.nunziotech.koradest.feature.servizi.career.PointsFormatter
import com.nunziotech.koradest.feature.servizi.career.RequirementCard
import com.nunziotech.koradest.feature.servizi.career.ScoreCard
import com.nunziotech.koradest.feature.servizi.career.TeacherSummaryCard
import com.nunziotech.koradest.feature.servizi.career.durationText
import com.nunziotech.koradest.feature.servizi.career.projectionRows
import com.nunziotech.koradest.feature.servizi.career.sectionTitle
import com.nunziotech.koradest.feature.servizi.career.shortCode
import com.nunziotech.koradest.module.scoring.CareerApplications
import com.nunziotech.koradest.module.scoring.CareerEngine

internal fun LazyListScope.summaryPage(
    state: CareerUiState,
    onEvent: (CareerEvent) -> Unit,
    onExportPdf: () -> Unit,
) {
    val requirement = state.requirement ?: return
    if (state.hasDeclaredProfiles) {
        item(key = "active-profiles") {
            val codes = state.activeProfiles.joinToString(", ") { it.shortCode() }
            Explanation(stringResource(R.string.career_active_profiles_banner, codes))
        }
    }
    item(key = "requirement") { RequirementCard(requirement) }
    state.permanentToday?.let { permanent ->
        item(key = "permanent") {
            ListRow(
                icon = Icons.Filled.WorkspacePremium,
                accent = Accent.SECONDARY,
                title = stringResource(R.string.career_permanent_score),
                subtitle = stringResource(
                    R.string.career_permanent_detail,
                    PointsFormatter.format(permanent.cultureMilli),
                    PointsFormatter.format(permanent.serviceMilli),
                ),
                highlight = PointsFormatter.format(permanent.totalMilli),
            )
        }
    }
    item(key = "score") { ScoreCard(state, onEvent) }
    state.entitlements?.let { entitlements ->
        item(key = "entitlements") {
            ContractEntitlementsCard(
                summary = entitlements,
                onToggleChildren = { onEvent(CareerEvent.HasChildrenToggled(it)) },
            )
        }
    }
    state.checklist?.let { status ->
        item(key = "checklist") { CareerChecklistCard(status) }
    }
    state.teacherSummary?.let { teacher ->
        item(key = "teacher") { TeacherSummaryCard(teacher) }
    }
    item(key = "export-pdf") {
        ActionButton(
            stringResource(R.string.career_export_pdf),
            Icons.Filled.CloudDownload,
            onExportPdf,
        )
    }
    val hasResolvedGrade = CareerApplications.resolvedAccessGrade(state.scoring, state.effectiveTarget) != null
    val missing = buildList {
        if (state.scoring.applications.isEmpty()) add(R.string.career_missing_applications to CareerTab.APPLICATIONS)
        if (state.scoring.services.isEmpty()) add(R.string.career_missing_services to CareerTab.SERVICES)
        if (!hasResolvedGrade) add(R.string.career_missing_diploma_grade to CareerTab.TITLES)
        if (state.scoring.titles.isEmpty()) add(R.string.career_missing_titles to CareerTab.TITLES)
    }
    if (state.importable.isNotEmpty()) {
        item(key = "import") {
            ActionButton(
                pluralStringResource(R.plurals.career_import_offer, state.importable.size, state.importable.size),
                Icons.Filled.CloudDownload,
            ) { onEvent(CareerEvent.ImportToggled(true)) }
        }
    }
    if (missing.isNotEmpty()) {
        sectionTitle("missing-title", R.string.career_missing)
        items(missing.size, key = { "missing-$it" }) { index ->
            ListRow(
                icon = Icons.Filled.Info,
                accent = Accent.TERTIARY,
                title = stringResource(missing[index].first),
                onClick = { onEvent(CareerEvent.TabSelected(missing[index].second)) },
            )
        }
    }
    sectionTitle("numbers-title", R.string.career_numbers)
    item(key = "numbers") {
        val served = state.scoring.services.flatMap {
            CareerEngine.pieces(it.start, minOf(it.end, state.today), emptyList())
        }
        StatGrid(
            listOf(
                Stat(
                    stringResource(R.string.career_total_service),
                    durationText(CareerEngine.merge(served).sumOf(CareerEngine::commercialDays)),
                ),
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
    sectionTitle("projection-title", R.string.career_projection)
    projectionRows(state)
    item(key = "disclaimer") { Explanation(stringResource(R.string.career_disclaimer)) }
}
