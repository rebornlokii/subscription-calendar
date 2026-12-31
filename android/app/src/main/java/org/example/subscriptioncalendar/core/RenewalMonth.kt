package org.example.subscriptioncalendar.core

import java.time.LocalDate
import kotlin.math.max

/**
 * Port of `RenewalMonth` in Renewal.swift: one calendar page. Builds the 5/6
 * week grid (weeks start Monday like the iOS app), groups the month's
 * occurrences per day and tracks the outstanding amount.
 */
class RenewalMonth(
    date: LocalDate,
    val today: LocalDate,
    val config: CalendarConfig,
    plans: List<Renewal>,
) {
    /** First day of the month (Swift `interval.start`). */
    val first: LocalDate = config.startOfMonth(date)

    /** Exclusive end (Swift `interval.end`). */
    val end: LocalDate = first.plusMonths(1)

    /** Grid cells covering the month, padded to whole weeks (Swift `dates`). */
    val dates: List<LocalDate>

    /** Every scheduled occurrence, sorted by date (stable, insertion order kept). */
    val events: List<RenewalOccurrence>

    /** Occurrences grouped by the day they fall due (Swift `grouped`). */
    val grouped: Map<LocalDate, List<RenewalOccurrence>>

    /** The month's occurrences that still count toward the displayed total. */
    val outstanding: List<RenewalOccurrence>

    /** True when `today` falls inside this month. */
    val current: Boolean get() = first <= today && today < end

    /** True when the whole month lies before `today`. */
    val past: Boolean get() = end <= today

    /** Sum of the outstanding occurrences, in cents. */
    val cents: Long get() = outstanding.sumOf { it.renewal.cents }

    /** Where a new subscription starts (Swift `defaultStart`). */
    val defaultStart: LocalDate get() = if (current) today else first

    init {
        // Swift: (weekday + 7 - firstWeekday) % 7 with Sunday == 1; here
        // dayOfWeek.value is Monday == 1, so the offsets match exactly.
        val firstIndex = (first.dayOfWeek.value - config.firstWeekday + 7) % 7
        val numberOfDays = first.lengthOfMonth()
        val total = max(35, ((firstIndex + numberOfDays + 6) / 7) * 7)
        dates = (0 until total).map { first.plusDays((it - firstIndex).toLong()) }
        val all = plans.flatMap { plan ->
            plan.datesIn(first, end).map { RenewalOccurrence(plan, it) }
        }.sortedBy { it.date }
        events = all
        grouped = all.groupBy { it.date }
        outstanding = if (current) all.filter { it.date >= today } else all
    }

    /** Cents due on `date` (Swift `total(on:)` as Decimal; kept in cents). */
    fun total(onDate: LocalDate): Long =
        grouped[onDate].orEmpty().sumOf { it.renewal.cents }

    /** Swift extension in CalendarScreen.swift: caption under the total. */
    val caption: String
        get() {
            if (current) return "Remaining this month"
            val name = first.format(config.formatters.monthWide)
            return if (past) "Scheduled in $name" else "Due in $name"
        }

    /** Swift extension in MonthDetail.swift: "January 2027". */
    val period: String get() = first.format(config.formatters.monthYear)

    /** Swift `amountLabel`. */
    val amountLabel: String
        get() {
            val name = first.format(config.formatters.monthWide)
            if (current) return "Remaining in $name"
            return if (past) "Scheduled in $name" else "Due in $name"
        }

    /** Swift `fullAmount`: every scheduled occurrence, past ones included. */
    val fullAmount: Long get() = events.sumOf { it.renewal.cents }

    /** A category's share of the month (Swift `Group` in MonthDetail.swift). */
    data class Group(val kind: RenewalKind, val cents: Long, val count: Int)

    /** Categories sorted by cents descending, ties by raw value (Swift `groups`). */
    val groups: List<Group>
        get() = events
            .groupBy { it.renewal.kind }
            .map { (kind, entries) ->
                Group(kind, entries.sumOf { it.renewal.cents }, entries.size)
            }
            .sortedWith(compareByDescending<Group> { it.cents }.thenBy { it.kind.rawName })
}
