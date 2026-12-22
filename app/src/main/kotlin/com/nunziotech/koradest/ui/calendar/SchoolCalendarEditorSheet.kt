package com.nunziotech.koradest.ui.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.R
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun SchoolCalendarEditorSheet(
    existing: SchoolCalendarEvent?,
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        category: CalendarEventCategory,
        startDate: LocalDate,
        endDate: LocalDate,
        allDay: Boolean,
        timeRange: String,
        hours: Double?,
        locationOrSchool: String,
        notes: String,
    ) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val editableCategories = remember {
        CalendarEventCategory.entries.filterNot { it == CalendarEventCategory.HOLIDAY }
    }
    var category by remember(existing) {
        mutableStateOf(
            existing?.category?.takeUnless { it == CalendarEventCategory.HOLIDAY }
                ?: CalendarEventCategory.SCHOOL_CLOSURE,
        )
    }
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var startDate by remember(existing, initialDate) { mutableStateOf(existing?.startDate ?: initialDate) }
    var endDate by remember(existing, initialDate) { mutableStateOf(existing?.endDate ?: initialDate) }
    var allDay by remember(existing) { mutableStateOf(existing?.allDay ?: true) }
    var timeRange by remember(existing) { mutableStateOf(existing?.timeRange.orEmpty()) }
    var hoursText by remember(existing) {
        mutableStateOf(existing?.hours?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() }.orEmpty())
    }
    var locationOrSchool by remember(existing) { mutableStateOf(existing?.locationOrSchool.orEmpty()) }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.M)
            .padding(bottom = Spacing.Xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        Text(
            text = stringResource(
                if (existing == null) R.string.school_calendar_editor_new else R.string.school_calendar_editor_edit,
            ),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )

        Text(
            text = stringResource(R.string.school_calendar_category),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
        ) {
            editableCategories.forEach { cat ->
                val selected = category == cat
                FilterChip(
                    selected = selected,
                    onClick = { category = cat },
                    label = { Text(cat.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = cat.accentColor.copy(alpha = 0.22f),
                        selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                    ),
                )
            }
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(stringResource(R.string.school_calendar_field_title)) },
            placeholder = { Text(stringResource(R.string.school_calendar_field_title_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            OutlinedButton(
                onClick = { pickingStart = true },
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Dal ${ItalianSchoolCalendar.formatShortDate(startDate)}", maxLines = 1)
            }
            OutlinedButton(
                onClick = { pickingEnd = true },
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Al ${ItalianSchoolCalendar.formatShortDate(endDate)}", maxLines = 1)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.school_calendar_all_day),
                style = MaterialTheme.typography.bodyLarge,
            )
            Switch(checked = allDay, onCheckedChange = { allDay = it })
        }

        if (!allDay) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                OutlinedTextField(
                    value = timeRange,
                    onValueChange = { timeRange = it },
                    label = { Text(stringResource(R.string.school_calendar_field_time)) },
                    placeholder = { Text("08:00–10:00") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = hoursText,
                    onValueChange = { hoursText = it.replace(',', '.') },
                    label = { Text(stringResource(R.string.school_calendar_field_hours)) },
                    placeholder = { Text("2.0") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
        } else if (category == CalendarEventCategory.RECOVERY || category == CalendarEventCategory.PERMIT) {
            OutlinedTextField(
                value = hoursText,
                onValueChange = { hoursText = it.replace(',', '.') },
                label = { Text(stringResource(R.string.school_calendar_field_hours_optional)) },
                placeholder = { Text("Es. 6.0") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        OutlinedTextField(
            value = locationOrSchool,
            onValueChange = { locationOrSchool = it },
            label = { Text(stringResource(R.string.school_calendar_field_location)) },
            placeholder = { Text(stringResource(R.string.school_calendar_field_location_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text(stringResource(R.string.school_calendar_field_notes)) },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            if (onDelete != null) {
                OutlinedButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.school_calendar_delete_confirm), color = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.school_calendar_cancel))
            }
            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    val parsedHours = hoursText.trim().toDoubleOrNull()?.takeIf { it > 0.0 }
                    onSave(title, category, startDate, endDate, allDay, timeRange, parsedHours, locationOrSchool, notes)
                },
            ) {
                Text(stringResource(R.string.school_calendar_save))
            }
        }
        Spacer(Modifier.height(Spacing.S))
    }

    if (pickingStart) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = startDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { pickingStart = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            startDate = picked
                            if (endDate.isBefore(picked)) endDate = picked
                        }
                        pickingStart = false
                    },
                ) { Text(stringResource(R.string.school_calendar_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { pickingStart = false }) { Text(stringResource(R.string.school_calendar_cancel)) }
            },
        ) { DatePicker(state = state) }
    }

    if (pickingEnd) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = endDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { pickingEnd = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            endDate = if (picked.isBefore(startDate)) startDate else picked
                        }
                        pickingEnd = false
                    },
                ) { Text(stringResource(R.string.school_calendar_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { pickingEnd = false }) { Text(stringResource(R.string.school_calendar_cancel)) }
            },
        ) { DatePicker(state = state) }
    }
}
