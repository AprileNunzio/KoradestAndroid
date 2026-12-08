package com.nunziotech.koradest.feature.servizi.career.titles

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.ChoiceChips
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.Pill
import com.nunziotech.koradest.core.designsystem.rich.Stat
import com.nunziotech.koradest.core.designsystem.rich.StatGrid
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.feature.servizi.R
import com.nunziotech.koradest.feature.servizi.career.ActionButton
import com.nunziotech.koradest.feature.servizi.career.CareerEvent
import com.nunziotech.koradest.feature.servizi.career.CareerUiState
import com.nunziotech.koradest.feature.servizi.career.PointsFormatter
import com.nunziotech.koradest.feature.servizi.career.icon
import com.nunziotech.koradest.feature.servizi.career.labelRes
import com.nunziotech.koradest.feature.servizi.career.sectionTitle
import com.nunziotech.koradest.feature.servizi.career.shortCode
import com.nunziotech.koradest.module.scoring.ThirdBandEngine
import com.nunziotech.koradest.module.scoring.Title
import com.nunziotech.koradest.module.scoring.TitleCategory
import com.nunziotech.koradest.module.scoring.TitleKind

internal fun LazyListScope.titlesPage(
    state: CareerUiState,
    onEvent: (CareerEvent) -> Unit,
    searchQuery: String = "",
    onSearchChanged: (String) -> Unit = {},
) {
    item(key = "titles-summary") { TitlesSummaryCard(state) }
    item(key = "add-title") {
        ActionButton(stringResource(R.string.career_add_title), Icons.Filled.Add) { onEvent(CareerEvent.NewTitle) }
    }
    val allTitles = state.scoring.titles.sortedByDescending { it.obtainedOn }
    if (allTitles.isEmpty()) {
        item(key = "titles-empty") { Explanation(stringResource(R.string.career_titles_empty)) }
        return
    }
    item(key = "title-search") {
        androidx.compose.material3.OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChanged,
            label = { Text(stringResource(R.string.career_titles_search_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    item(key = "title-filters") {
        val options: List<TitleCategory?> = listOf(null) + TitleCategory.entries
        ChoiceChips(
            options = options,
            selected = state.titleCategoryFilter,
            label = { stringResource(it.labelRes()) },
            onSelected = { onEvent(CareerEvent.TitleCategorySelected(it)) },
        )
    }
    val needle = searchQuery.trim().lowercase()
    val byCat = state.titleCategoryFilter?.let { cat -> allTitles.filter { it.kind.category == cat } } ?: allTitles
    val filtered = if (needle.isEmpty()) {
        byCat
    } else {
        byCat.filter { title ->
            title.name.lowercase().contains(needle) ||
                title.issuer.lowercase().contains(needle) ||
                title.certificateCode.lowercase().contains(needle)
        }
    }
    if (filtered.isEmpty()) {
        item(key = "titles-search-empty") { Explanation(stringResource(R.string.career_titles_search_empty)) }
        return
    }
    val counted = state.scoreEndOfYear?.culture.orEmpty().associate { it.item to it.milli }
    if (state.titleCategoryFilter == null) {
        val grouped = filtered.groupBy { it.kind.category }
        TitleCategory.entries.forEach { category ->
            val itemsInCat = grouped[category].orEmpty()
            if (itemsInCat.isNotEmpty()) {
                sectionTitle("cat-${category.name}", category.labelRes())
                items(itemsInCat.size, key = { "title-${itemsInCat[it].id}" }) { index ->
                    TitleRow(itemsInCat[index], state, counted, onEvent)
                }
            }
        }
    } else {
        items(filtered.size, key = { "title-${filtered[it].id}" }) { index ->
            TitleRow(filtered[index], state, counted, onEvent)
        }
    }
    item(key = "titles-note") { Explanation(stringResource(R.string.career_titles_note)) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TitlesSummaryCard(state: CareerUiState) {
    val academicCount = state.scoring.titles.count { it.kind.isAcademic }
    val certsCount = state.scoring.titles.size - academicCount
    val hasCiad = state.scoring.titles.any { it.kind == TitleKind.DIGITAL_LITERACY }
    val culturePoints = state.scoreToday?.cultureMilli ?: 0
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Text(
                stringResource(R.string.career_titles_summary_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            StatGrid(
                listOf(
                    Stat(stringResource(R.string.career_titles_summary_academic), academicCount.toString()),
                    Stat(stringResource(R.string.career_titles_summary_certs), certsCount.toString()),
                    Stat(
                        stringResource(R.string.career_titles_summary_points, state.effectiveTarget.shortCode()),
                        PointsFormatter.format(culturePoints),
                    ),
                ),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
            ) {
                Pill(
                    text = stringResource(if (hasCiad) R.string.career_titles_ciad_ok else R.string.career_titles_ciad_missing),
                    accent = if (hasCiad) Accent.PRIMARY else Accent.TERTIARY,
                )
            }
        }
    }
}

@Composable
private fun TitleRow(
    item: Title,
    state: CareerUiState,
    counted: Map<com.nunziotech.koradest.module.scoring.CultureItem, Int>,
    onEvent: (CareerEvent) -> Unit,
) {
    val culturePoints = item.kind.culture?.let { counted[it] }
    val gradePoints = item.parsedGradeFraction()?.let { ThirdBandEngine.gradeMilli(it) }?.takeIf { it > 0 }
    val expired = item.expiresOn != null && item.expiresOn!!.isBefore(state.today)
    val inApplication = item.id in state.titlesInApplications
    val formattedGrade = buildString {
        if (item.grade.isNotBlank()) {
            append(item.grade)
            if (item.gradeScale != null && !item.grade.contains('/')) {
                append("/${item.gradeScale}")
            }
            if (item.honors) append(" L")
        }
    }.takeIf { it.isNotBlank() }

    val highlight = when {
        expired -> stringResource(R.string.career_title_expired_tag)
        item.obtainedOn.isAfter(state.today) -> stringResource(R.string.career_planned)
        inApplication -> stringResource(R.string.career_title_used_in_app)
        else -> null
    }
    ListRow(
        icon = item.kind.icon(),
        accent = when {
            expired -> Accent.TERTIARY
            item.obtainedOn.isAfter(state.today) -> Accent.TERTIARY
            inApplication -> Accent.SECONDARY
            else -> Accent.PRIMARY
        },
        title = item.name,
        highlight = highlight,
        subtitle = listOfNotNull(
            stringResource(item.kind.labelRes()),
            shortDate(item.obtainedOn),
            item.issuer.takeIf { it.isNotBlank() },
            formattedGrade,
            item.hours?.let { androidx.compose.ui.res.pluralStringResource(R.plurals.career_title_hours_row, it, it) },
            item.certificateCode.takeIf { it.isNotBlank() },
            item.expiresOn?.let { stringResource(R.string.career_title_expires_row, shortDate(it)) },
        ).joinToString(" · "),
        onClick = { onEvent(CareerEvent.EditTitle(item.id)) },
        trailing = {
            val badgeText = when {
                culturePoints != null -> "+" + PointsFormatter.format(culturePoints)
                gradePoints != null -> PointsFormatter.format(gradePoints) + " pt"
                else -> stringResource(R.string.career_no_points)
            }
            Text(
                badgeText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
        },
    )
}
