package org.example.subscriptioncalendar

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import org.example.subscriptioncalendar.core.BillingDay
import org.example.subscriptioncalendar.core.CalendarConfig
import org.example.subscriptioncalendar.core.Renewal
import org.example.subscriptioncalendar.core.RenewalKind
import org.example.subscriptioncalendar.core.RenewalMonth
import org.example.subscriptioncalendar.core.RenewalOrder
import org.example.subscriptioncalendar.core.SubscriptionReview
import org.example.subscriptioncalendar.data.RenewalStore
import java.time.LocalDate

/** Port of the private `Route` enum in RenewalCalendar.swift. */
sealed interface Route {
    val id: String

    data class Day(val date: LocalDate) : Route {
        override val id: String get() = "day-$date"
    }

    data class Editor(val plan: Renewal) : Route {
        override val id: String get() = plan.id.toString()
    }

    data object Summary : Route {
        override val id: String get() = "summary"
    }
}

/**
 * State host for the calendar: the session store, the reference day, the
 * focused month, the active route and the list sort order. Port of the
 * `@State` fields in RenewalCalendar.swift plus the sample data wiring from
 * SubscriptionCalendar.swift.
 */
class CalendarViewModel(sample: Boolean) : ViewModel() {

    /** With sample data, the calendar opens January 2027 from a fixed December reference day. */
    val referenceDay: BillingDay? = if (sample) BillingDay(2026, 12, 29) else null
    private val initialMonth: BillingDay? = if (sample) BillingDay(2027, 1, 1) else null

    val store = RenewalStore(if (sample) Sample.plans else emptyList())
    val review = SubscriptionReview()

    var config by mutableStateOf(CalendarConfig.current())
        private set
    var now by mutableStateOf(referenceDay?.date() ?: LocalDate.now(config.zone))
        private set
    var focus by mutableStateOf(initialMonth)
    var route by mutableStateOf<Route?>(null)
    var sort by mutableStateOf(RenewalOrder.BY_DATE)

    /** The displayed month (Swift `model`). */
    val month: RenewalMonth
        get() = RenewalMonth(
            date = focus?.date() ?: now,
            today = now,
            config = config,
            plans = store.plans,
        )

    /** Swift `refresh()`: recompute "today" (pinned to the reference day in the demo). */
    fun refresh() {
        config = CalendarConfig.current()
        now = referenceDay?.date() ?: LocalDate.now(config.zone)
        if (store.unavailable) store.reload()
    }

    /** Swift `select(_:)`: jump to a date's month, or today's month when it is current. */
    fun select(date: LocalDate) {
        focus = if (config.sameMonth(date, now)) null else BillingDay.of(config.startOfMonth(date))
    }

    /** Swift `draft(_:)`: a new, empty subscription starting on `date`. */
    fun draft(date: LocalDate): Renewal =
        Renewal(name = "", cents = 0L, start = BillingDay.of(date)).copy(iconKey = "automatic")
}

/** Sample data from SubscriptionCalendar.swift: nine fictional monthly subscriptions. */
object Sample {
    fun day(year: Int, month: Int, day: Int) = BillingDay(year, month, day)

    val plans: List<Renewal>
        get() {
            data class Entry(val number: Int, val name: String, val cents: Long, val kind: RenewalKind)
            val entries = listOf(
                Entry(2, "Pool pass", 2800L, RenewalKind.FITNESS),
                Entry(5, "Music lessons", 1800L, RenewalKind.MUSIC),
                Entry(9, "Cloud backup", 349L, RenewalKind.CLOUD),
                Entry(12, "Film club", 999L, RenewalKind.FILM),
                Entry(12, "Book circle", 750L, RenewalKind.BOOKS),
                Entry(12, "Studio tools", 1400L, RenewalKind.TOOLS),
                Entry(18, "Yoga class", 1600L, RenewalKind.FITNESS),
                Entry(22, "Piano practice", 899L, RenewalKind.MUSIC),
                Entry(27, "Photo storage", 450L, RenewalKind.CLOUD),
            )
            return entries.map { (number, name, cents, kind) ->
                Renewal(name = name, cents = cents, start = day(2026, 11, number), kind = kind)
            }
        }
}
