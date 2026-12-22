package com.nunziotech.koradest.ui.calendar

import androidx.compose.ui.graphics.Color
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlinx.serialization.Serializable

enum class CalendarViewMode(val label: String) {
    LIST("Lista"),
    MONTH("Mensile"),
    YEAR("Annuale"),
}

@Serializable
enum class CalendarEventCategory(
    val label: String,
    val shortLabel: String,
    val accentHex: Long,
) {
    HOLIDAY("Festività nazionale", "Festività", 0xFFD32F2F),
    SCHOOL_CLOSURE("Chiusura scuola", "Chiusure", 0xFFE65100),
    VACATION("Ferie", "Ferie", 0xFF00796B),
    RECOVERY("Recupero / Riposo", "Recuperi", 0xFF1565C0),
    PERMIT("Permesso", "Permessi", 0xFF6A1B9A),
    SCHOOL_DEADLINE("Scadenza / Evento", "Scadenze", 0xFF00838F),
    OTHER("Altro / Nota", "Altro", 0xFF455A64);

    val accentColor: Color get() = Color(accentHex)
}

data class SchoolYear(val startYear: Int) {
    val endYear: Int get() = startYear + 1
    val label: String get() = "$startYear/$endYear"
    val startDate: LocalDate get() = LocalDate.of(startYear, 9, 1)
    val endDate: LocalDate get() = LocalDate.of(endYear, 8, 31)

    val months: List<YearMonth>
        get() = (0L until 12L).map { YearMonth.of(startYear, 9).plusMonths(it) }

    fun contains(date: LocalDate): Boolean = !date.isBefore(startDate) && !date.isAfter(endDate)

    companion object {
        fun of(date: LocalDate): SchoolYear =
            if (date.monthValue >= 9) SchoolYear(date.year) else SchoolYear(date.year - 1)
    }
}

@Serializable
data class SchoolCalendarEvent(
    val id: String,
    val title: String,
    val category: CalendarEventCategory,
    val startDateIso: String,
    val endDateIso: String = startDateIso,
    val allDay: Boolean = true,
    val timeRange: String = "",
    val hours: Double? = null,
    val notes: String = "",
    val locationOrSchool: String = "",
    val isAutomatic: Boolean = false,
) {
    val startDate: LocalDate get() = LocalDate.parse(startDateIso)
    val endDate: LocalDate get() = LocalDate.parse(endDateIso)
    val dayCount: Int get() = (ChronoUnit.DAYS.between(startDate, endDate).toInt() + 1).coerceAtLeast(1)

    fun occursOn(date: LocalDate): Boolean = !date.isBefore(startDate) && !date.isAfter(endDate)

    fun overlaps(year: SchoolYear): Boolean =
        !endDate.isBefore(year.startDate) && !startDate.isAfter(year.endDate)

    fun expandedDatesWithin(year: SchoolYear): List<LocalDate> {
        val from = if (startDate.isBefore(year.startDate)) year.startDate else startDate
        val to = if (endDate.isAfter(year.endDate)) year.endDate else endDate
        if (from.isAfter(to)) return emptyList()
        val days = ChronoUnit.DAYS.between(from, to).toInt()
        return (0..days).map { from.plusDays(it.toLong()) }
    }
}

data class SchoolYearSummary(
    val holidaysCount: Int = 0,
    val closuresDays: Int = 0,
    val vacationDays: Int = 0,
    val recoveryDays: Int = 0,
    val recoveryHours: Double = 0.0,
    val permitDays: Int = 0,
    val permitHours: Double = 0.0,
    val deadlinesCount: Int = 0,
)

object ItalianSchoolCalendar {

    private val italianLocale = Locale.forLanguageTag("it-IT")
    private val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", italianLocale)

    fun formatDateWithWeekday(date: LocalDate): String {
        val dayName = date.dayOfWeek.getDisplayName(TextStyle.FULL, italianLocale)
            .replaceFirstChar { it.titlecase(italianLocale) }
        return "$dayName ${date.format(dateFormatter)}"
    }

    fun formatRangeWithWeekday(start: LocalDate, end: LocalDate): String =
        if (start == end) {
            formatDateWithWeekday(start)
        } else {
            "${formatDateWithWeekday(start)} → ${formatDateWithWeekday(end)}"
        }

    fun formatMonthTitle(month: YearMonth): String {
        val name = month.month.getDisplayName(TextStyle.FULL, italianLocale)
            .replaceFirstChar { it.titlecase(italianLocale) }
        return "$name ${month.year}"
    }

    fun formatShortDate(date: LocalDate): String = date.format(dateFormatter)

    /** Standard Gregorian Computus algorithm to compute Easter Sunday for any year. */
    fun easterSunday(year: Int): LocalDate {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = ((h + l - 7 * m + 114) % 31) + 1
        return LocalDate.of(year, month, day)
    }

    fun holidaysForSchoolYear(year: SchoolYear): List<SchoolCalendarEvent> {
        val s = year.startYear
        val e = year.endYear
        val easter = easterSunday(e)
        val easterMonday = easter.plusDays(1)
        val raw = listOf(
            LocalDate.of(s, 11, 1) to "Tutti i Santi (Ognissanti)",
            LocalDate.of(s, 12, 8) to "Immacolata Concezione",
            LocalDate.of(s, 12, 25) to "Natale",
            LocalDate.of(s, 12, 26) to "Santo Stefano",
            LocalDate.of(e, 1, 1) to "Capodanno",
            LocalDate.of(e, 1, 6) to "Epifania",
            easter to "Pasqua",
            easterMonday to "Lunedì dell'Angelo (Pasquetta)",
            LocalDate.of(e, 4, 25) to "Festa della Liberazione",
            LocalDate.of(e, 5, 1) to "Festa dei Lavoratori",
            LocalDate.of(e, 6, 2) to "Festa della Repubblica",
            LocalDate.of(e, 8, 15) to "Ferragosto",
        )
        return raw.sortedBy { it.first }.map { (date, name) ->
            SchoolCalendarEvent(
                id = "holiday-$date",
                title = name,
                category = CalendarEventCategory.HOLIDAY,
                startDateIso = date.toString(),
                endDateIso = date.toString(),
                allDay = true,
                notes = "Festività nazionale obbligatoria (calendario scolastico italiano).",
                isAutomatic = true,
            )
        }
    }

    fun schoolMilestonesForYear(year: SchoolYear): List<SchoolCalendarEvent> {
        val s = year.startYear
        val e = year.endYear
        return listOf(
            SchoolCalendarEvent(
                id = "milestone-start-$s",
                title = "Inizio anno scolastico $s/$e",
                category = CalendarEventCategory.SCHOOL_DEADLINE,
                startDateIso = LocalDate.of(s, 9, 1).toString(),
                notes = "Presa di servizio e avvio attività dell'anno scolastico (data regionale avvio lezioni variabile).",
                isAutomatic = true,
            ),
            SchoolCalendarEvent(
                id = "milestone-cu-$e",
                title = "Cassa allargata e consegna CU altro datore",
                category = CalendarEventCategory.SCHOOL_DEADLINE,
                startDateIso = LocalDate.of(e, 1, 12).toString(),
                notes = "Termine utile per consegnare la CU di altri datori per il conguaglio NoiPA.",
                isAutomatic = true,
            ),
            SchoolCalendarEvent(
                id = "milestone-conguaglio-$e",
                title = "Conguaglio IRPEF NoiPA",
                category = CalendarEventCategory.SCHOOL_DEADLINE,
                startDateIso = LocalDate.of(e, 2, 28).toString(),
                notes = "Termine ordinario per il ricalcolo fiscale annuale sul cedolino di febbraio.",
                isAutomatic = true,
            ),
            SchoolCalendarEvent(
                id = "milestone-3006-$e",
                title = "Termine contratti TD 30/06",
                category = CalendarEventCategory.SCHOOL_DEADLINE,
                startDateIso = LocalDate.of(e, 6, 30).toString(),
                notes = "Scadenza contratti al 30 giugno (verifica ferie residue e finestra NASpI entro 68 giorni).",
                isAutomatic = true,
            ),
            SchoolCalendarEvent(
                id = "milestone-end-$e",
                title = "Fine anno scolastico $s/$e",
                category = CalendarEventCategory.SCHOOL_DEADLINE,
                startDateIso = LocalDate.of(e, 8, 31).toString(),
                notes = "Conclusione dell'anno scolastico e scadenza contratti annuali al 31 agosto.",
                isAutomatic = true,
            ),
        )
    }

    fun isHolidayOrSunday(date: LocalDate, holidayDates: Set<LocalDate>): Boolean =
        date.dayOfWeek == DayOfWeek.SUNDAY || date in holidayDates
}
