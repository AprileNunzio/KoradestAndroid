package com.nunziotech.koradest.feature.servizi.career.applications

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Checkbox
import com.nunziotech.koradest.core.designsystem.component.ExpressiveFilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.nunziotech.koradest.core.designsystem.component.ChoiceField
import com.nunziotech.koradest.core.designsystem.component.DateField
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.ChoiceChips
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.ResponsiveRowOrColumn
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.feature.servizi.R
import com.nunziotech.koradest.feature.servizi.career.ActionButton
import com.nunziotech.koradest.feature.servizi.career.ApplicationForm
import com.nunziotech.koradest.feature.servizi.career.CareerEvent
import com.nunziotech.koradest.feature.servizi.career.CareerFormScaffold
import com.nunziotech.koradest.feature.servizi.career.CareerUiState
import com.nunziotech.koradest.feature.servizi.career.labelRes
import com.nunziotech.koradest.feature.servizi.career.shortCode
import com.nunziotech.koradest.module.scoring.ApplicationStatus
import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.CareerApplication
import com.nunziotech.koradest.module.scoring.RankingType
import com.nunziotech.koradest.module.scoring.Title
import com.nunziotech.koradest.module.scoring.decrees.DecreeId
import com.nunziotech.koradest.module.scoring.decrees.DecreeRegistry

internal fun LazyListScope.applicationsPage(
    state: CareerUiState,
    onEvent: (CareerEvent) -> Unit,
) {
    item(key = "add-app") {
        ActionButton(stringResource(R.string.career_add_application), Icons.Filled.Add) {
            onEvent(CareerEvent.NewApplication)
        }
    }
    if (state.scoring.applications.isEmpty()) {
        item(key = "apps-empty") { Explanation(stringResource(R.string.career_applications_empty)) }
        return
    }
    val titlesById = state.scoring.titles.associateBy { it.id }
    val ordered = state.scoring.applications.sortedByDescending { it.submittedOn ?: state.today }
    items(ordered.size, key = { "app-${ordered[it].id}" }) { index ->
        ApplicationRow(
            application = ordered[index],
            titlesById = titlesById,
            onClick = { onEvent(CareerEvent.EditApplication(ordered[index].id)) },
        )
    }
}

@Composable
private fun ApplicationRow(
    application: CareerApplication,
    titlesById: Map<String, Title>,
    onClick: () -> Unit,
) {
    val profilesText = buildList {
        for (profile in application.profiles.sortedBy { it.ordinal }) {
            add("${profile.shortCode()} (${stringResource(profile.labelRes())})")
        }
    }.joinToString(", ").takeIf { it.isNotBlank() }
    val diplomaName = application.accessTitleId?.let { titlesById[it]?.name }
    val attachedCount = application.attachedTitleIds.count { it in titlesById }
    val resolvedDecree = DecreeRegistry.resolveForApplication(application).shortReference
    val subtitle = listOfNotNull(
        listOfNotNull(
            stringResource(application.rankingType.labelRes()),
            application.periodLabel.takeIf { it.isNotBlank() },
            resolvedDecree.takeIf { application.rankingType == RankingType.THIRD_BAND_ATA },
            application.province.takeIf { it.isNotBlank() },
        ).joinToString(" · "),
        profilesText,
        diplomaName,
        if (attachedCount > 0) {
            androidx.compose.ui.res.pluralStringResource(R.plurals.career_application_titles_summary, attachedCount, attachedCount)
        } else {
            null
        },
        application.submittedOn?.let { shortDate(it) },
        application.protocol.takeIf { it.isNotBlank() }?.let { stringResource(R.string.career_protocol_row, it) },
    ).joinToString("\n")
    ListRow(
        icon = Icons.AutoMirrored.Filled.Assignment,
        accent = when (application.status) {
            ApplicationStatus.RANKED -> Accent.PRIMARY
            ApplicationStatus.SUBMITTED -> Accent.SECONDARY
            ApplicationStatus.DRAFT -> Accent.TERTIARY
            ApplicationStatus.EXPIRED -> Accent.NEUTRAL
        },
        title = application.title,
        highlight = stringResource(application.status.labelRes()),
        subtitle = subtitle,
        onClick = onClick,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ApplicationFormScreen(
    form: ApplicationForm,
    availableTitles: List<Title>,
    snackbar: SnackbarHostState,
    onEvent: (CareerEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val change: (ApplicationForm) -> Unit = { onEvent(CareerEvent.ApplicationChanged(it)) }
    val academicTitles = availableTitles.filter { it.kind.isAcademic }
    val otherTitles = availableTitles.filterNot { it.id == form.accessTitleId }

    CareerFormScaffold(
        title = stringResource(if (form.isNew) R.string.career_add_application else R.string.career_edit_application),
        isNew = form.isNew,
        ready = form.isReady,
        snackbar = snackbar,
        onEvent = onEvent,
        modifier = modifier,
    ) {
        Explanation(stringResource(R.string.career_application_hint))
        ChoiceField(
            value = form.rankingType,
            options = RankingType.entries,
            optionLabel = { stringResource(it.labelRes()) },
            onSelect = { change(form.copy(rankingType = it)) },
            label = stringResource(R.string.career_application_ranking_type),
        )
        if (form.rankingType == RankingType.THIRD_BAND_ATA) {
            val decreeOptions: List<DecreeId?> = listOf(null) + DecreeId.ThirdBandOrdered
            ChoiceField(
                value = form.decreeId,
                options = decreeOptions,
                optionLabel = { id ->
                    id?.let { "${it.shortReference} · ${it.trienniumLabel}" }
                        ?: stringResource(R.string.career_application_decree_auto)
                },
                onSelect = { selected ->
                    change(
                        form.copy(
                            decreeId = selected,
                            periodLabel = selected?.trienniumLabel ?: form.periodLabel,
                        ),
                    )
                },
                label = stringResource(R.string.career_application_decree),
            )
        }
        OutlinedTextField(
            value = form.title,
            onValueChange = { change(form.copy(title = it.take(160))) },
            label = { Text(stringResource(R.string.career_application_title)) },
            placeholder = { Text(stringResource(R.string.career_application_title_placeholder)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        ResponsiveRowOrColumn(
            horizontalSpacing = Spacing.Xs,
            verticalSpacing = Spacing.Xs,
            first = { fieldModifier ->
                OutlinedTextField(
                    value = form.periodLabel,
                    onValueChange = { change(form.copy(periodLabel = it.take(40))) },
                    label = { Text(stringResource(R.string.career_application_period)) },
                    singleLine = true,
                    modifier = fieldModifier,
                )
            },
            second = { fieldModifier ->
                OutlinedTextField(
                    value = form.province,
                    onValueChange = { change(form.copy(province = it.take(80))) },
                    label = { Text(stringResource(R.string.career_application_province)) },
                    singleLine = true,
                    modifier = fieldModifier,
                )
            },
        )
        DateField(
            value = form.submittedOn,
            onValueChange = { change(form.copy(submittedOn = it)) },
            label = stringResource(R.string.career_application_date),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = form.protocol,
            onValueChange = { change(form.copy(protocol = it.take(80))) },
            label = { Text(stringResource(R.string.career_application_protocol)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(stringResource(R.string.career_application_status), style = MaterialTheme.typography.titleSmall)
        ChoiceChips(
            options = ApplicationStatus.entries,
            selected = form.status,
            label = { stringResource(it.labelRes()) },
            onSelected = { change(form.copy(status = it)) },
        )
        Text(stringResource(R.string.career_application_profiles), style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
        ) {
            AtaProfile.entries.forEach { profile ->
                val selected = profile in form.profiles
                ExpressiveFilterChip(
                    selected = selected,
                    onClick = {
                        val updated = if (selected) form.profiles - profile else form.profiles + profile
                        change(form.copy(profiles = updated))
                    },
                    label = { Text("${profile.shortCode()} · ${stringResource(profile.labelRes())}") },
                )
            }
        }
        Text(stringResource(R.string.career_application_access_diploma), style = MaterialTheme.typography.titleSmall)
        if (academicTitles.isEmpty()) {
            Explanation(stringResource(R.string.career_application_no_titles_hint))
        } else {
            val options = listOf<String?>(null) + academicTitles.map { it.id }
            val byId = academicTitles.associateBy { it.id }
            ChoiceField(
                value = form.accessTitleId,
                options = options,
                optionLabel = { id ->
                    if (id == null) {
                        stringResource(R.string.career_application_no_diploma)
                    } else {
                        val item = byId[id]
                        if (item != null && item.grade.isNotBlank()) "${item.name} (${item.grade})" else item?.name.orEmpty()
                    }
                },
                onSelect = { selectedId ->
                    change(form.copy(accessTitleId = selectedId, attachedTitleIds = form.attachedTitleIds - setOfNotNull(selectedId)))
                },
                label = stringResource(R.string.career_application_access_diploma),
            )
        }
        Text(stringResource(R.string.career_application_attached_titles), style = MaterialTheme.typography.titleSmall)
        if (otherTitles.isEmpty()) {
            Explanation(stringResource(R.string.career_application_no_titles_hint))
        } else {
            SurfaceCard {
                Column(modifier = Modifier.padding(Spacing.Xs)) {
                    otherTitles.forEach { title ->
                        val checked = title.id in form.attachedTitleIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Dimensions.MinTouchTarget)
                                .toggleable(
                                    value = checked,
                                    role = Role.Checkbox,
                                    onValueChange = { next ->
                                        val updated = if (next) form.attachedTitleIds + title.id else form.attachedTitleIds - title.id
                                        change(form.copy(attachedTitleIds = updated))
                                    },
                                )
                                .padding(horizontal = Spacing.Xs, vertical = Spacing.Xxs),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = checked, onCheckedChange = null)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title.name, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    listOfNotNull(
                                        stringResource(title.kind.labelRes()),
                                        title.issuer.takeIf { it.isNotBlank() },
                                        title.grade.takeIf { it.isNotBlank() },
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
        OutlinedTextField(
            value = form.notes,
            onValueChange = { change(form.copy(notes = it.take(1000))) },
            label = { Text(stringResource(R.string.career_notes)) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
