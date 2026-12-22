package com.nunziotech.koradest.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SchoolCalendarUiState(
    val today: LocalDate = LocalDate.now(),
    val schoolYear: SchoolYear = SchoolYear.of(LocalDate.now()),
    val viewMode: CalendarViewMode = CalendarViewMode.MONTH,
    val selectedMonth: YearMonth = YearMonth.from(LocalDate.now()),
    val selectedDate: LocalDate = LocalDate.now(),
    val categoryFilter: CalendarEventCategory? = null,
    val allEvents: List<SchoolCalendarEvent> = emptyList(),
    val holidayDates: Set<LocalDate> = emptySet(),
    val eventsByDate: Map<LocalDate, List<SchoolCalendarEvent>> = emptyMap(),
    val summary: SchoolYearSummary = SchoolYearSummary(),
) {
    val filteredEvents: List<SchoolCalendarEvent>
        get() = if (categoryFilter == null) allEvents else allEvents.filter { it.category == categoryFilter }

    val selectedDayEvents: List<SchoolCalendarEvent>
        get() = eventsByDate[selectedDate].orEmpty()
            .filter { categoryFilter == null || it.category == categoryFilter }
}

private data class CalendarNavState(
    val schoolYear: SchoolYear,
    val viewMode: CalendarViewMode,
    val selectedMonth: YearMonth,
    val selectedDate: LocalDate,
    val categoryFilter: CalendarEventCategory?,
)

@HiltViewModel
class SchoolCalendarViewModel @Inject constructor(
    private val repository: SchoolCalendarRepository,
) : ViewModel() {

    private val today: LocalDate = LocalDate.now()
    private val navState = MutableStateFlow(
        CalendarNavState(
            schoolYear = SchoolYear.of(today),
            viewMode = CalendarViewMode.MONTH,
            selectedMonth = YearMonth.from(today),
            selectedDate = today,
            categoryFilter = null,
        ),
    )

    val state: StateFlow<SchoolCalendarUiState> = combine(
        navState,
        repository.observeUserEvents(),
    ) { nav, userEvents ->
        val holidays = ItalianSchoolCalendar.holidaysForSchoolYear(nav.schoolYear)
        val milestones = ItalianSchoolCalendar.schoolMilestonesForYear(nav.schoolYear)
        val userInYear = userEvents.filter { it.overlaps(nav.schoolYear) }
        val all = (holidays + milestones + userInYear)
            .sortedWith(compareBy<SchoolCalendarEvent> { it.startDate }.thenBy { it.category.ordinal }.thenBy { it.title })

        val byDate = mutableMapOf<LocalDate, MutableList<SchoolCalendarEvent>>()
        all.forEach { event ->
            event.expandedDatesWithin(nav.schoolYear).forEach { date ->
                byDate.getOrPut(date) { mutableListOf() }.add(event)
            }
        }

        val summary = SchoolYearSummary(
            holidaysCount = holidays.size,
            closuresDays = userInYear.filter { it.category == CalendarEventCategory.SCHOOL_CLOSURE }
                .sumOf { it.expandedDatesWithin(nav.schoolYear).size },
            vacationDays = userInYear.filter { it.category == CalendarEventCategory.VACATION }
                .sumOf { it.expandedDatesWithin(nav.schoolYear).size },
            recoveryDays = userInYear.filter { it.category == CalendarEventCategory.RECOVERY }
                .sumOf { it.expandedDatesWithin(nav.schoolYear).size },
            recoveryHours = userInYear.filter { it.category == CalendarEventCategory.RECOVERY }
                .sumOf { it.hours ?: 0.0 },
            permitDays = userInYear.filter { it.category == CalendarEventCategory.PERMIT }
                .sumOf { it.expandedDatesWithin(nav.schoolYear).size },
            permitHours = userInYear.filter { it.category == CalendarEventCategory.PERMIT }
                .sumOf { it.hours ?: 0.0 },
            deadlinesCount = (milestones + userInYear.filter { it.category == CalendarEventCategory.SCHOOL_DEADLINE }).size,
        )

        SchoolCalendarUiState(
            today = today,
            schoolYear = nav.schoolYear,
            viewMode = nav.viewMode,
            selectedMonth = nav.selectedMonth,
            selectedDate = nav.selectedDate,
            categoryFilter = nav.categoryFilter,
            allEvents = all,
            holidayDates = holidays.map { it.startDate }.toSet(),
            eventsByDate = byDate,
            summary = summary,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        SchoolCalendarUiState(today = today),
    )

    fun setViewMode(mode: CalendarViewMode) {
        navState.value = navState.value.copy(viewMode = mode)
    }

    fun setCategoryFilter(category: CalendarEventCategory?) {
        navState.value = navState.value.copy(categoryFilter = category)
    }

    fun shiftSchoolYear(delta: Int) {
        val current = navState.value
        val nextYear = SchoolYear(current.schoolYear.startYear + delta)
        val nextDate = if (nextYear.contains(today)) today else nextYear.startDate
        navState.value = current.copy(
            schoolYear = nextYear,
            selectedMonth = YearMonth.from(nextDate),
            selectedDate = nextDate,
        )
    }

    fun shiftMonth(delta: Long) {
        val current = navState.value
        val nextMonth = current.selectedMonth.plusMonths(delta)
        val nextYear = SchoolYear.of(nextMonth.atDay(1))
        val nextDate = if (YearMonth.from(today) == nextMonth) today else nextMonth.atDay(1)
        navState.value = current.copy(
            schoolYear = nextYear,
            selectedMonth = nextMonth,
            selectedDate = nextDate,
        )
    }

    fun goToToday() {
        val current = navState.value
        navState.value = current.copy(
            schoolYear = SchoolYear.of(today),
            selectedMonth = YearMonth.from(today),
            selectedDate = today,
        )
    }

    fun selectDate(date: LocalDate) {
        val current = navState.value
        navState.value = current.copy(
            selectedDate = date,
            selectedMonth = YearMonth.from(date),
            schoolYear = SchoolYear.of(date),
        )
    }

    fun openMonth(month: YearMonth) {
        val current = navState.value
        val date = if (YearMonth.from(today) == month) today else month.atDay(1)
        navState.value = current.copy(
            selectedMonth = month,
            selectedDate = date,
            viewMode = CalendarViewMode.MONTH,
        )
    }

    fun saveEvent(
        existingId: String?,
        title: String,
        category: CalendarEventCategory,
        startDate: LocalDate,
        endDate: LocalDate,
        allDay: Boolean,
        timeRange: String,
        hours: Double?,
        locationOrSchool: String,
        notes: String,
    ) {
        val normalizedEnd = if (endDate.isBefore(startDate)) startDate else endDate
        val event = SchoolCalendarEvent(
            id = existingId ?: UUID.randomUUID().toString(),
            title = title.trim(),
            category = category,
            startDateIso = startDate.toString(),
            endDateIso = normalizedEnd.toString(),
            allDay = allDay,
            timeRange = if (allDay) "" else timeRange.trim(),
            hours = hours,
            notes = notes.trim(),
            locationOrSchool = locationOrSchool.trim(),
            isAutomatic = false,
        )
        viewModelScope.launch {
            repository.upsert(event)
            navState.value = navState.value.copy(
                selectedDate = startDate,
                selectedMonth = YearMonth.from(startDate),
                schoolYear = SchoolYear.of(startDate),
            )
        }
    }

    fun deleteEvent(eventId: String) {
        viewModelScope.launch {
            repository.delete(eventId)
        }
    }
}
