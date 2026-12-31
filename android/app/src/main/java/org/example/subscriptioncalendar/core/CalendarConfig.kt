package org.example.subscriptioncalendar.core

import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * The app calendar: gregorian, the user's zone and locale, weeks starting on
 * Monday (Swift pins `firstWeekday = 2`). Port of the `calendar` value in
 * RenewalCalendar.swift, hoisted so non-Composable code can use it.
 *
 * @param firstWeekday ISO day number that starts the week (1 = Monday).
 */
data class CalendarConfig(
    val zone: ZoneId,
    val locale: Locale,
    val firstWeekday: Int = 1,
) {
    /** Formatters named after the Date.FormatStyle combinations used on iOS. */
    val formatters: CalendarFormatters = CalendarFormatters(locale)

    /** The current local day ("today") in this calendar. */
    fun today(): LocalDate = LocalDate.now(zone)

    fun startOfMonth(date: LocalDate): LocalDate =
        date.withDayOfMonth(1)

    /** True when both dates fall in the same month (`toGranularity: .month`). */
    fun sameMonth(a: LocalDate, b: LocalDate): Boolean =
        a.year == b.year && a.month == b.month

    /** True when both dates fall in the same year (`toGranularity: .year`). */
    fun sameYear(a: LocalDate, b: LocalDate): Boolean = a.year == b.year

    companion object {
        fun current(): CalendarConfig = CalendarConfig(ZoneId.systemDefault(), Locale.getDefault())
    }
}

/** Locale-aware patterns matching the iOS `Date.FormatStyle` usages. */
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
