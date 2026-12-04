package com.nunziotech.koradest.feature.servizi.career.services

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Work
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.GroupTitle
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.feature.servizi.R
import com.nunziotech.koradest.feature.servizi.career.ActionButton
import com.nunziotech.koradest.feature.servizi.career.CareerEvent
import com.nunziotech.koradest.feature.servizi.career.CareerUiState
import com.nunziotech.koradest.feature.servizi.career.contractLabel
import com.nunziotech.koradest.feature.servizi.career.durationText
import com.nunziotech.koradest.feature.servizi.career.labelRes
import com.nunziotech.koradest.module.scoring.CareerEngine
import com.nunziotech.koradest.module.scoring.ServiceKind
import com.nunziotech.koradest.module.scoring.ServicePeriod
import com.nunziotech.koradest.module.scoring.ThirdBandEngine

internal enum class ServiceQuickFilter { ALL, UNCLASSIFIED, RUNNING, ATA, SCHOOL }

internal fun LazyListScope.servicesPage(
    state: CareerUiState,
    onEvent: (CareerEvent) -> Unit,
    onPickPolisPdf: () -> Unit,
    searchQuery: String = "",
    onSearchChanged: (String) -> Unit = {},
    quickFilter: ServiceQuickFilter = ServiceQuickFilter.ALL,
    onQuickFilterChanged: (ServiceQuickFilter) -> Unit = {},
) {
    item(key = "add") {
        ActionButton(stringResource(R.string.career_add_service), Icons.Filled.Add) { onEvent(CareerEvent.NewService) }
    }
    if (state.importable.isNotEmpty()) {
        item(key = "import") {
            ActionButton(
                pluralStringResource(R.plurals.career_import_offer, state.importable.size, state.importable.size),
                Icons.Filled.CloudDownload,
            ) { onEvent(CareerEvent.ImportToggled(true)) }
        }
    }
    item(key = "import-polis") {
        ActionButton(
            stringResource(R.string.career_polis_import),
            Icons.Filled.UploadFile,
            onPickPolisPdf,
        )
    }
    if (state.scoring.services.isEmpty()) {
        item(key = "empty") { Explanation(stringResource(R.string.career_services_empty)) }
        return
    }
    val unclassifiedCount = state.scoring.services.count { !it.isClassified }
    if (unclassifiedCount > 0) {
        item(key = "unclassified-banner") {
            Explanation(
                pluralStringResource(R.plurals.career_unclassified_banner, unclassifiedCount, unclassifiedCount),
            )
        }
    }
    item(key = "services-search") {
        androidx.compose.material3.OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChanged,
            label = { androidx.compose.material3.Text(stringResource(R.string.career_services_search_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    item(key = "services-filters") {
        val options = buildList {
            add(ServiceQuickFilter.ALL)
            if (unclassifiedCount > 0) add(ServiceQuickFilter.UNCLASSIFIED)
            add(ServiceQuickFilter.RUNNING)
            add(ServiceQuickFilter.ATA)
            add(ServiceQuickFilter.SCHOOL)
        }
        com.nunziotech.koradest.core.designsystem.rich.ChoiceChips(
            options = options,
            selected = quickFilter,
            label = {
                stringResource(
                    when (it) {
                        ServiceQuickFilter.ALL -> R.string.career_services_filter_all
                        ServiceQuickFilter.UNCLASSIFIED -> R.string.career_services_filter_unclassified
                        ServiceQuickFilter.RUNNING -> R.string.career_services_filter_running
                        ServiceQuickFilter.ATA -> R.string.career_services_filter_ata
                        ServiceQuickFilter.SCHOOL -> R.string.career_services_filter_school
                    },
                )
            },
            onSelected = onQuickFilterChanged,
        )
    }
    val needle = searchQuery.trim().lowercase()
    val filtered = state.scoring.services.filter { period ->
        val matchesFilter = when (quickFilter) {
            ServiceQuickFilter.ALL -> true
            ServiceQuickFilter.UNCLASSIFIED -> !period.isClassified
            ServiceQuickFilter.RUNNING -> !period.start.isAfter(state.today) && !period.end.isBefore(state.today)
            ServiceQuickFilter.ATA -> period.role != null
            ServiceQuickFilter.SCHOOL -> period.kind == ServiceKind.OTHER_SCHOOL
        }
        val matchesQuery = needle.isEmpty() ||
            period.schoolName.lowercase().contains(needle) ||
            period.schoolCode.lowercase().contains(needle) ||
            period.teachingClassCode.lowercase().contains(needle) ||
            period.notes.lowercase().contains(needle) ||
            period.role?.name?.lowercase()?.contains(needle) == true
        matchesFilter && matchesQuery
    }
    if (filtered.isEmpty()) {
        item(key = "filter-empty") { Explanation(stringResource(R.string.career_services_filter_empty)) }
        return
    }
    val years = filtered.groupBy { ThirdBandEngine.schoolYearOf(it.start) }.toSortedMap(reverseOrder())
    years.forEach { (year, services) ->
        item(key = "year-$year") {
            GroupTitle(
                stringResource(R.string.career_school_year, year, (year + 1) % 100),
                Modifier.semantics { heading() },
            )
        }
        val ordered = services.sortedByDescending { it.start }
        items(ordered.size, key = { "service-${ordered[it].id}" }) { index ->
            ServiceRow(ordered[index], state, onEvent)
        }
    }
}

@Composable
private fun ServiceRow(period: ServicePeriod, state: CareerUiState, onEvent: (CareerEvent) -> Unit) {
    val unclassified = !period.isClassified
    val future = period.start.isAfter(state.today)
    val running = !future && !period.end.isBefore(state.today)
    val role = when {
        unclassified -> stringResource(R.string.career_unclassified_role)
        period.role != null -> stringResource(period.role!!.labelRes())
        period.kind == ServiceKind.STATE_ADMINISTRATION -> stringResource(R.string.career_nature_administration)
        period.teachingClassCode.isNotBlank() ->
            "${stringResource(R.string.career_nature_school)} · ${period.teachingClassCode}"
        else -> stringResource(R.string.career_nature_school)
    }
    val days = CareerEngine.commercialDays(period.start..period.end)
    ListRow(
        icon = Icons.Filled.Work,
        accent = when {
            unclassified -> Accent.TERTIARY
            future -> Accent.TERTIARY
            running -> Accent.PRIMARY
            else -> Accent.NEUTRAL
        },
        title = role,
        highlight = when {
            unclassified -> stringResource(R.string.career_unclassified_badge)
            future -> stringResource(R.string.career_planned)
            running -> stringResource(R.string.career_ongoing)
            else -> null
        },
        subtitle = listOfNotNull(
            "${shortDate(period.start)} → ${shortDate(period.end)} · ${durationText(days)}",
            period.schoolName.takeIf { it.isNotBlank() },
            stringResource(period.sector.labelRes()),
            period.schoolCode.takeIf { it.isNotBlank() },
            stringResource(contractLabel(period.contract)) + " · " +
                stringResource(R.string.career_hours_row, period.weeklyHours, period.fullHours),
            period.protocol.takeIf { it.isNotBlank() }?.let { stringResource(R.string.career_protocol_row, it) },
            period.notes.takeIf { it.isNotBlank() },
        ).joinToString("\n"),
        onClick = { onEvent(CareerEvent.EditService(period.id)) },
    )
}
