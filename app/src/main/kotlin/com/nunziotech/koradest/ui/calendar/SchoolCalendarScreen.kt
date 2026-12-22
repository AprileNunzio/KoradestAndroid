package com.nunziotech.koradest.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.R
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.rich.GlassBadge
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.appear
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private val HolidayRed = Color(0xFFD32F2F)
private val WeekdayHeaders = listOf("L", "M", "M", "G", "V", "S", "D")
private val ItalianLocale = Locale.forLanguageTag("it-IT")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchoolCalendarScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SchoolCalendarViewModel = hiltViewModel(),
) {
    val state = viewModel.state.collectAsStateWithLifecycle().value
    var editorOpen by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<SchoolCalendarEvent?>(null) }
    var prefillDate by remember { mutableStateOf<LocalDate?>(null) }
    var pendingDelete by remember { mutableStateOf<SchoolCalendarEvent?>(null) }

    ScreenScaffold(
        title = stringResource(R.string.school_calendar_title),
        onBack = onBack,
        modifier = modifier,
    ) { padding ->
        Box(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier.widthIn(max = Dimensions.ContentMaxWidth),
                contentPadding = PaddingValues(
                    start = Spacing.M,
                    end = Spacing.M,
                    top = Spacing.S,
                    bottom = 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                item(key = "calendar-hero") {
                    CalendarHeroCard(
                        schoolYear = state.schoolYear,
                        onPrevYear = { viewModel.shiftSchoolYear(-1) },
                        onNextYear = { viewModel.shiftSchoolYear(1) },
                        onToday = viewModel::goToToday,
                    )
                }

                item(key = "calendar-kpis") {
                    SummaryKpiStrip(summary = state.summary)
                }

                item(key = "calendar-mode") {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        CalendarViewMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = state.viewMode == mode,
                                onClick = { viewModel.setViewMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = CalendarViewMode.entries.size,
                                ),
                                label = { Text(mode.label, maxLines = 1) },
                            )
                        }
                    }
                }

                item(key = "calendar-filters") {
                    CategoryFilterStrip(
                        selected = state.categoryFilter,
                        onSelect = viewModel::setCategoryFilter,
                    )
                }

                when (state.viewMode) {
                    CalendarViewMode.LIST -> {
                        val grouped = state.filteredEvents.groupBy { YearMonth.from(it.startDate) }
                        if (grouped.isEmpty()) {
                            item(key = "list-empty") {
                                EmptyEventsCard(stringResource(R.string.school_calendar_empty))
                            }
                        } else {
                            grouped.forEach { (month, events) ->
                                item(key = "list-header-$month") {
                                    Text(
                                        text = ItalianSchoolCalendar.formatMonthTitle(month),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(top = Spacing.Xs, start = Spacing.Xxs),
                                    )
                                }
                                items(events, key = { "ev-${it.id}" }) { event ->
                                    CalendarEventCard(
                                        event = event,
                                        onEdit = {
                                            editingEvent = event
                                            prefillDate = event.startDate
                                            editorOpen = true
                                        },
                                        onDelete = { pendingDelete = event },
                                    )
                                }
                            }
                        }
                    }

                    CalendarViewMode.MONTH -> {
                        item(key = "month-grid") {
                            MonthlyCalendarCard(
                                month = state.selectedMonth,
                                today = state.today,
                                selectedDate = state.selectedDate,
                                holidayDates = state.holidayDates,
                                eventsByDate = state.eventsByDate,
                                categoryFilter = state.categoryFilter,
                                onPrevMonth = { viewModel.shiftMonth(-1) },
                                onNextMonth = { viewModel.shiftMonth(1) },
                                onSelectDate = viewModel::selectDate,
                            )
                        }
                        item(key = "selected-day-header") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = ItalianSchoolCalendar.formatDateWithWeekday(state.selectedDate),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (ItalianSchoolCalendar.isHolidayOrSunday(state.selectedDate, state.holidayDates)) {
                                        HolidayRed
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                                TextButton(
                                    onClick = {
                                        editingEvent = null
                                        prefillDate = state.selectedDate
                                        editorOpen = true
                                    },
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.school_calendar_add_day))
                                }
                            }
                        }
                        val dayEvents = state.selectedDayEvents
                        if (dayEvents.isEmpty()) {
                            item(key = "day-empty") {
                                EmptyEventsCard(stringResource(R.string.school_calendar_day_empty))
                            }
                        } else {
                            items(dayEvents, key = { "day-ev-${it.id}" }) { event ->
                                CalendarEventCard(
                                    event = event,
                                    onEdit = {
                                        editingEvent = event
                                        prefillDate = event.startDate
                                        editorOpen = true
                                    },
                                    onDelete = { pendingDelete = event },
                                )
                            }
                        }
                    }

                    CalendarViewMode.YEAR -> {
                        val monthPairs = state.schoolYear.months.chunked(2)
                        items(monthPairs, key = { pair -> "row-${pair.first()}" }) { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                            ) {
                                pair.forEach { month ->
                                    MiniMonthCard(
                                        month = month,
                                        today = state.today,
                                        holidayDates = state.holidayDates,
                                        eventsByDate = state.eventsByDate,
                                        categoryFilter = state.categoryFilter,
                                        onClick = { viewModel.openMonth(month) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
            ExtendedFloatingActionButton(
                onClick = {
                    editingEvent = null
                    prefillDate = state.selectedDate
                    editorOpen = true
                },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.school_calendar_add)) },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(Spacing.M),
            )
        }
    }

    if (editorOpen) {
        ModalBottomSheet(
            onDismissRequest = { editorOpen = false },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            SchoolCalendarEditorSheet(
                existing = editingEvent,
                initialDate = prefillDate ?: state.selectedDate,
                onDismiss = { editorOpen = false },
                onSave = { title, category, start, end, allDay, timeRange, hours, location, notes ->
                    viewModel.saveEvent(
                        existingId = editingEvent?.id,
                        title = title,
                        category = category,
                        startDate = start,
                        endDate = end,
                        allDay = allDay,
                        timeRange = timeRange,
                        hours = hours,
                        locationOrSchool = location,
                        notes = notes,
                    )
                    editorOpen = false
                },
                onDelete = editingEvent?.takeUnless { it.isAutomatic }?.let { ev ->
                    {
                        editorOpen = false
                        pendingDelete = ev
                    }
                },
            )
        }
    }

    pendingDelete?.let { ev ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.school_calendar_delete_title)) },
            text = { Text(stringResource(R.string.school_calendar_delete_message, ev.title)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteEvent(ev.id)
                        pendingDelete = null
                    },
                ) {
                    Text(stringResource(R.string.school_calendar_delete_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.school_calendar_cancel))
                }
            },
        )
    }
}

@Composable
private fun CalendarHeroCard(
    schoolYear: SchoolYear,
    onPrevYear: () -> Unit,
    onNextYear: () -> Unit,
    onToday: () -> Unit,
) {
    GradientCard(
        colors = Gradients.Berry,
        modifier = Modifier.appear(0),
        watermark = Icons.Filled.CalendarMonth,
    ) {
        Column(
            modifier = Modifier.padding(Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassBadge(Icons.Filled.CalendarMonth)
                Surface(
                    onClick = onToday,
                    shape = CircleShape,
                    color = OnGradient.copy(alpha = 0.22f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = Spacing.S, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Today,
                            contentDescription = null,
                            tint = OnGradient,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.school_calendar_today),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = OnGradient,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onPrevYear) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.school_calendar_prev_year),
                        tint = OnGradient,
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.school_calendar_school_year, schoolYear.label),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = OnGradient,
                    )
                    Text(
                        text = "01/09/${schoolYear.startYear} – 31/08/${schoolYear.endYear}",
                        style = MaterialTheme.typography.bodySmall,
                        color = OnGradient.copy(alpha = 0.9f),
                    )
                }
                IconButton(onClick = onNextYear) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.school_calendar_next_year),
                        tint = OnGradient,
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryKpiStrip(summary: SchoolYearSummary) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
    ) {
        KpiChip("Festività", "${summary.holidaysCount}", HolidayRed)
        KpiChip("Chiusure", "${summary.closuresDays} gg", CalendarEventCategory.SCHOOL_CLOSURE.accentColor)
        KpiChip("Ferie", "${summary.vacationDays} gg", CalendarEventCategory.VACATION.accentColor)
        val recText = if (summary.recoveryHours > 0) "${summary.recoveryDays} gg · ${formatHours(summary.recoveryHours)}h" else "${summary.recoveryDays} gg"
        KpiChip("Recuperi", recText, CalendarEventCategory.RECOVERY.accentColor)
        val permText = if (summary.permitHours > 0) "${summary.permitDays} gg · ${formatHours(summary.permitHours)}h" else "${summary.permitDays} gg"
        KpiChip("Permessi", permText, CalendarEventCategory.PERMIT.accentColor)
    }
}

@Composable
private fun KpiChip(label: String, value: String, accent: Color) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = accent.copy(alpha = 0.14f),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = Spacing.S, vertical = Spacing.Xs),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = accent,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CategoryFilterStrip(
    selected: CalendarEventCategory?,
    onSelect: (CalendarEventCategory?) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
    ) {
        FilterChip(
            selected = selected == null,
            onClick = { onSelect(null) },
            label = { Text(stringResource(R.string.school_laws_filter_all)) },
        )
        CalendarEventCategory.entries.forEach { cat ->
            val isSelected = selected == cat
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(if (isSelected) null else cat) },
                label = { Text(cat.shortLabel) },
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(cat.accentColor, CircleShape),
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = cat.accentColor.copy(alpha = 0.2f),
                    selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        }
    }
}

@Composable
private fun MonthlyCalendarCard(
    month: YearMonth,
    today: LocalDate,
    selectedDate: LocalDate,
    holidayDates: Set<LocalDate>,
    eventsByDate: Map<LocalDate, List<SchoolCalendarEvent>>,
    categoryFilter: CalendarEventCategory?,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
) {
    val firstDay = month.atDay(1)
    val leadingBlanks = (firstDay.dayOfWeek.value - 1).coerceIn(0, 6)
    val totalDays = month.lengthOfMonth()
    val cells = List(leadingBlanks) { null } + (1..totalDays).map { month.atDay(it) }
    val rows = cells.chunked(7)

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onPrevMonth) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = null,
                    )
                }
                Text(
                    text = ItalianSchoolCalendar.formatMonthTitle(month),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                IconButton(onClick = onNextMonth) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                WeekdayHeaders.forEachIndexed { idx, day ->
                    Text(
                        text = day,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (idx == 6) HolidayRed else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            rows.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    for (i in 0 until 7) {
                        val date = week.getOrNull(i)
                        if (date == null) {
                            Spacer(Modifier.weight(1f).aspectRatio(1f))
                        } else {
                            val dayEvents = eventsByDate[date].orEmpty()
                                .filter { categoryFilter == null || it.category == categoryFilter }
                            val isHoliday = date in holidayDates
                            val isRedDay = ItalianSchoolCalendar.isHolidayOrSunday(date, holidayDates)
                            val isSelected = date == selectedDate
                            val isToday = date == today

                            val bgColor = when {
                                isSelected -> MaterialTheme.colorScheme.primaryContainer
                                isHoliday -> HolidayRed.copy(alpha = 0.14f)
                                else -> Color.Transparent
                            }
                            val textColor = when {
                                isHoliday || isRedDay -> HolidayRed
                                isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                                else -> MaterialTheme.colorScheme.onSurface
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(bgColor)
                                    .then(
                                        if (isToday) {
                                            Modifier.border(
                                                width = 1.5.dp,
                                                color = MaterialTheme.colorScheme.primary,
                                                shape = RoundedCornerShape(12.dp),
                                            )
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .clickable { onSelectDate(date) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = date.dayOfMonth.toString(),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isSelected || isToday || isHoliday) FontWeight.Bold else FontWeight.Medium,
                                        color = textColor,
                                    )
                                    if (dayEvents.isNotEmpty()) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            dayEvents.map { it.category }.distinct().take(3).forEach { cat ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .background(cat.accentColor, CircleShape),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniMonthCard(
    month: YearMonth,
    today: LocalDate,
    holidayDates: Set<LocalDate>,
    eventsByDate: Map<LocalDate, List<SchoolCalendarEvent>>,
    categoryFilter: CalendarEventCategory?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val firstDay = month.atDay(1)
    val leadingBlanks = (firstDay.dayOfWeek.value - 1).coerceIn(0, 6)
    val cells = List(leadingBlanks) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    val rows = cells.chunked(7)
    val monthTitle = month.month.getDisplayName(TextStyle.FULL, ItalianLocale)
        .replaceFirstChar { it.titlecase(ItalianLocale) }

    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(Spacing.Xs),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = monthTitle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (YearMonth.from(today) == month) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = month.year.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            rows.forEach { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (i in 0 until 7) {
                        val date = week.getOrNull(i)
                        if (date == null) {
                            Spacer(Modifier.weight(1f).height(16.dp))
                        } else {
                            val dayEvents = eventsByDate[date].orEmpty()
                                .filter { categoryFilter == null || it.category == categoryFilter }
                            val isHoliday = date in holidayDates
                            val isRedDay = ItalianSchoolCalendar.isHolidayOrSunday(date, holidayDates)
                            val dotColor = dayEvents.firstOrNull()?.category?.accentColor

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(16.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isHoliday -> HolidayRed.copy(alpha = 0.2f)
                                            dotColor != null -> dotColor.copy(alpha = 0.18f)
                                            else -> Color.Transparent
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = date.dayOfMonth.toString(),
                                    fontSize = 9.sp,
                                    fontWeight = if (isHoliday || date == today || dotColor != null) FontWeight.Bold else FontWeight.Normal,
                                    color = when {
                                        isHoliday || isRedDay -> HolidayRed
                                        date == today -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalendarEventCard(
    event: SchoolCalendarEvent,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val accent = event.category.accentColor
    Card(
        onClick = { if (!event.isAutomatic) onEdit() },
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (event.category == CalendarEventCategory.HOLIDAY) {
                HolidayRed.copy(alpha = 0.08f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(Spacing.S),
            horizontalArrangement = Arrangement.spacedBy(Spacing.S),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(52.dp)
                    .background(
                        Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.65f))),
                        RoundedCornerShape(4.dp),
                    ),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = ItalianSchoolCalendar.formatRangeWithWeekday(event.startDate, event.endDate),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                )
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (event.category == CalendarEventCategory.HOLIDAY) HolidayRed else MaterialTheme.colorScheme.onSurface,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                ) {
                    Surface(shape = CircleShape, color = accent.copy(alpha = 0.16f)) {
                        Text(
                            text = event.category.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                    if (event.dayCount > 1) {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                            Text(
                                text = "${event.dayCount} giorni",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    event.hours?.takeIf { it > 0.0 }?.let { hrs ->
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.tertiaryContainer) {
                            Text(
                                text = "${formatHours(hrs)} ore",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                if (!event.allDay && event.timeRange.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = event.timeRange,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (event.locationOrSchool.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = event.locationOrSchool,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (event.notes.isNotBlank()) {
                    Text(
                        text = event.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (!event.isAutomatic) {
                Column(horizontalAlignment = Alignment.End) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = stringResource(R.string.school_calendar_edit),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.school_calendar_delete_confirm),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyEventsCard(message: String) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.M),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Icon(
                imageVector = Icons.Filled.CalendarMonth,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun formatHours(hours: Double): String =
    if (hours % 1.0 == 0.0) hours.toInt().toString() else String.format(ItalianLocale, "%.1f", hours)
