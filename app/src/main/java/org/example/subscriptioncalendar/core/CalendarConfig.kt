package org.example.subscriptioncalendar.core

import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Calendar settings for the app: Gregorian, in the user's zone and locale,
 * with weeks starting on Monday. The configuration is hoisted out of the
 * composables so plain model code can use the same calendar rules.
 *
 * @param firstWeekday ISO day number that starts the week (1 = Monday).
 */
data class CalendarConfig(
    val zone: ZoneId,
    val locale: Locale,
    val firstWeekday: Int = 1,
) {
    /** Date formatters for the styles used across the calendar UI. */
    val formatters: CalendarFormatters = CalendarFormatters(locale)

    /** The current local day ("today") in this calendar. */
    fun today(): LocalDate = LocalDate.now(zone)

    fun startOfMonth(date: LocalDate): LocalDate =
        date.withDayOfMonth(1)

    /** True when both dates fall in the same month. */
    fun sameMonth(a: LocalDate, b: LocalDate): Boolean =
        a.year == b.year && a.month == b.month

    /** True when both dates fall in the same year. */
    fun sameYear(a: LocalDate, b: LocalDate): Boolean = a.year == b.year

    companion object {
        fun current(): CalendarConfig = CalendarConfig(ZoneId.systemDefault(), Locale.getDefault())
    }
}

/** Locale-aware date patterns used by the calendar. */
class CalendarFormatters(locale: Locale) {
    val weekdayAbbrev: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE", locale)
    val weekdayWide: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE", locale)
    val monthWide: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM", locale)
    val monthAbbrev: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM", locale)
    val monthDay: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM d", locale)
    val monthDayYear: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM d, yyyy", locale)
    val weekdayMonthDay: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, MMMM d", locale)
    val weekdayAbbrevMonthAbbrevDay: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", locale)
    val monthYear: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", locale)
    val compactDate: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", locale)
}
