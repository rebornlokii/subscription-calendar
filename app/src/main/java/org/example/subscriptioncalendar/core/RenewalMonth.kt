package org.example.subscriptioncalendar.core

import java.time.LocalDate
import kotlin.math.max

/**
 * One calendar page for a month. Builds the 5/6-week grid (weeks start on
 * Monday), groups the month's occurrences by day and tracks the outstanding
 * amount.
 */
class RenewalMonth(
    date: LocalDate,
    val today: LocalDate,
    val config: CalendarConfig,
    plans: List<Renewal>,
) {
    /** First day of the month. */
    val first: LocalDate = config.startOfMonth(date)

    /** First day after the month (the exclusive end of the interval). */
    val end: LocalDate = first.plusMonths(1)

    /** Grid cells covering the month, padded to whole weeks. */
    val dates: List<LocalDate>

    /** Every scheduled occurrence, sorted by date (stable, insertion order kept). */
    val events: List<RenewalOccurrence>

    /** Occurrences grouped by the day they fall due. */
    val grouped: Map<LocalDate, List<RenewalOccurrence>>

    /** The month's occurrences that still count toward the displayed total. */
    val outstanding: List<RenewalOccurrence>

    /** True when `today` falls inside this month. */
    val current: Boolean get() = first <= today && today < end

    /** True when the whole month lies before `today`. */
    val past: Boolean get() = end <= today

    /** Sum of the outstanding occurrences, in cents. */
    val cents: Long get() = outstanding.sumOf { it.renewal.cents }

    /** Default start date for a new subscription created in this month. */
    val defaultStart: LocalDate get() = if (current) today else first

    init {
        // Leading cells before the 1st. dayOfWeek.value uses Monday == 1 and
        // firstWeekday is an ISO day number, so this modulo yields the offset.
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

    /** Total cents due on [onDate]. */
    fun total(onDate: LocalDate): Long =
        grouped[onDate].orEmpty().sumOf { it.renewal.cents }

    /** Caption shown under the rolling total. */
    val caption: String
        get() {
            if (current) return "Remaining this month"
            val name = first.format(config.formatters.monthWide)
            return if (past) "Scheduled in $name" else "Due in $name"
        }

    /** Month-and-year label, for example "January 2027". */
    val period: String get() = first.format(config.formatters.monthYear)

    /** Full sentence label describing the month's total state. */
    val amountLabel: String
        get() {
            val name = first.format(config.formatters.monthWide)
            if (current) return "Remaining in $name"
            return if (past) "Scheduled in $name" else "Due in $name"
        }

    /** Sum of every scheduled occurrence in the month, past ones included. */
    val fullAmount: Long get() = events.sumOf { it.renewal.cents }

    /** A category's share of the month's totals. */
    data class Group(val kind: RenewalKind, val cents: Long, val count: Int)

    /** Categories sorted by cents descending; ties broken by category name. */
    val groups: List<Group>
        get() = events
            .groupBy { it.renewal.kind }
            .map { (kind, entries) ->
                Group(kind, entries.sumOf { it.renewal.cents }, entries.size)
            }
            .sortedWith(compareByDescending<Group> { it.cents }.thenBy { it.kind.rawName })
}
