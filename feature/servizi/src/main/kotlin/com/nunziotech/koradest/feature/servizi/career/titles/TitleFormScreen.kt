package com.nunziotech.koradest.feature.servizi.career.titles

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveSwitch
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import com.nunziotech.koradest.core.designsystem.component.ExpressiveFilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import com.nunziotech.koradest.core.designsystem.component.ChoiceField
import com.nunziotech.koradest.core.designsystem.component.DateField
import com.nunziotech.koradest.core.designsystem.rich.ChoiceChips
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.feature.servizi.R
import com.nunziotech.koradest.feature.servizi.career.CareerEvent
import com.nunziotech.koradest.feature.servizi.career.CareerFormScaffold
import com.nunziotech.koradest.feature.servizi.career.GradeParser
import com.nunziotech.koradest.feature.servizi.career.PointsFormatter
import com.nunziotech.koradest.feature.servizi.career.TitleForm
import com.nunziotech.koradest.feature.servizi.career.labelRes
import com.nunziotech.koradest.feature.servizi.career.shortCode
import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.ThirdBandEngine
import com.nunziotech.koradest.module.scoring.TitleKind
import com.nunziotech.koradest.module.scoring.decrees.DecreeId

private const val NameLength = 160

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TitleFormScreen(
    form: TitleForm,
    snackbar: SnackbarHostState,
    onEvent: (CareerEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val change: (TitleForm) -> Unit = { onEvent(CareerEvent.TitleChanged(it)) }
    CareerFormScaffold(
        title = stringResource(if (form.isNew) R.string.career_add_title else R.string.career_edit_title),
        isNew = form.isNew,
        ready = form.isReady,
        snackbar = snackbar,
        onEvent = onEvent,
        modifier = modifier,
    ) {
        Explanation(stringResource(R.string.career_title_hint))
        ChoiceField(
            value = form.kind,
            options = TitleKind.Selectable,
            optionLabel = { stringResource(it.labelRes()) },
            onSelect = { selected ->
                val defaultScale = when (selected) {
                    TitleKind.DEGREE, TitleKind.SHORT_DEGREE, TitleKind.POSTGRADUATE -> 110
                    TitleKind.DIPLOMA, TitleKind.PROFESSIONAL_DIPLOMA -> 100
                    else -> null
                }
                change(form.copy(kind = selected, gradeScale = defaultScale))
            },
            label = stringResource(R.string.career_title_kind),
        )
        OutlinedTextField(
            value = form.name,
            onValueChange = { change(form.copy(name = it.take(NameLength))) },
            label = { Text(stringResource(R.string.career_title_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        DateField(
            value = form.date,
            onValueChange = { change(form.copy(date = it)) },
            label = stringResource(R.string.career_title_date),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = form.issuer,
            onValueChange = { change(form.copy(issuer = it.take(NameLength))) },
            label = { Text(stringResource(R.string.career_title_issuer)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        if (form.kind.isAcademic) {
            Text(stringResource(R.string.career_title_scale_label), style = MaterialTheme.typography.titleSmall)
            val scales: List<Int?> = GradeParser.Scales + listOf(null)
            ChoiceChips(
                options = scales,
                selected = form.gradeScale,
                label = { scale ->
                    if (scale == null) stringResource(R.string.career_title_scale_none)
                    else stringResource(R.string.career_scale, scale)
                },
                onSelected = { change(form.copy(gradeScale = it)) },
            )
            OutlinedTextField(
                value = form.grade,
                onValueChange = { change(form.copy(grade = it.take(20))) },
                label = { Text(stringResource(R.string.career_title_grade)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (form.gradeScale != null) KeyboardType.Decimal else KeyboardType.Text,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            val previewMilli = form.toTitle()?.parsedGradeFraction()?.let { ThirdBandEngine.gradeMilli(it) }
            if (previewMilli != null && previewMilli > 0) {
                Explanation(stringResource(R.string.career_title_grade_auto, PointsFormatter.format(previewMilli)))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimensions.MinTouchTarget)
                    .toggleable(
                        value = form.honors,
                        role = Role.Switch,
                        onValueChange = { change(form.copy(honors = it)) },
                    ),
                horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.career_title_honors), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                ExpressiveSwitch(checked = form.honors, onCheckedChange = null)
            }
        } else {
            OutlinedTextField(
                value = form.grade,
                onValueChange = { change(form.copy(grade = it.take(20))) },
                label = { Text(stringResource(R.string.career_title_grade)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = form.hours,
                onValueChange = { change(form.copy(hours = it.filter(Char::isDigit).take(4))) },
                label = { Text(stringResource(R.string.career_title_hours)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = form.certificateCode,
                onValueChange = { change(form.copy(certificateCode = it.take(80))) },
                label = { Text(stringResource(R.string.career_title_code)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            DateField(
                value = form.expiresOn,
                onValueChange = { change(form.copy(expiresOn = it)) },
                label = stringResource(R.string.career_title_expires),
                modifier = Modifier.fillMaxWidth(),
            )
            if (form.kind == TitleKind.DIGITAL_CERTIFICATION) {
                Text(
                    stringResource(R.string.career_title_safeguard_section),
                    style = MaterialTheme.typography.titleSmall,
                )
                Explanation(stringResource(R.string.career_title_safeguard_hint))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                ) {
                    AtaProfile.entries.filterNot { it == AtaProfile.SCHOOL_OPERATOR }.forEach { profile ->
                        val selected = profile in form.firstDeclaredDecreeByProfile
                        ExpressiveFilterChip(
                            selected = selected,
                            onClick = {
                                val next = if (selected) {
                                    form.firstDeclaredDecreeByProfile - profile
                                } else {
                                    form.firstDeclaredDecreeByProfile + (profile to DecreeId.DM_50_2021)
                                }
                                change(form.copy(firstDeclaredDecreeByProfile = next))
                            },
                            label = { Text(profile.shortCode()) },
                        )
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
