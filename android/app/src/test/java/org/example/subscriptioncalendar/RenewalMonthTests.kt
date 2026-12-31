package org.example.subscriptioncalendar

import org.example.subscriptioncalendar.core.BillingDay
import org.example.subscriptioncalendar.core.CalendarConfig
import org.example.subscriptioncalendar.core.Renewal
import org.example.subscriptioncalendar.core.RenewalCadence
import org.example.subscriptioncalendar.core.RenewalMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

/**
 * Port of `Tests/SubscriptionCalendarTests/RenewalMonthTests.swift` to JUnit4.
 *
 * The Swift suite builds its `calendar` as gregorian, GMT, with
 * `firstWeekday = 2` (Monday-first). That maps to a [CalendarConfig] with the
 * GMT zone and [Locale.US]: the `firstWeekday` default of `1` is the ISO
 * Monday. Where the Swift tests compared `Decimal` dollars, the port stays
 * in integer cents, the unit [RenewalMonth] actually reports.
 *
 * Runtime verification is external: these tests are compiled and executed by
 * the android-port harness, not in this repository.
 */
class RenewalMonthTests {

    private val calendar = CalendarConfig(ZoneId.of("GMT"), Locale.US)

    private fun date(year: Int, month: Int, day: Int) = LocalDate.of(year, month, day)

    private fun plan(start: LocalDate, cadence: RenewalCadence = RenewalCadence.MONTHLY, cents: Long = 100L) =
        Renewal(name = "Sample", cents = cents, start = BillingDay.of(start), cadence = cadence)

    private fun days(plan: Renewal, year: Int, month: Int, zone: ZoneId = ZoneId.of("GMT")): List<Int> {
        val config = calendar.copy(zone = zone)
        val monthStart = config.startOfMonth(LocalDate.of(year, month, 15))
        return plan.datesIn(monthStart, monthStart.plusMonths(1)).map { it.dayOfMonth }
    }

    @Test
    fun monthEndRecovers() {
        val item = plan(date(2027, 1, 31))
        assertEquals(listOf(28), days(item, 2027, 2))
        assertEquals(listOf(31), days(item, 2027, 3))
        assertEquals(listOf(30), days(item, 2027, 4))
        assertEquals(listOf(29), days(item, 2028, 2))
    }

    @Test
    fun annualLeapDayRecovers() {
        val item = plan(date(2024, 2, 29), RenewalCadence.YEARLY)
        assertEquals(listOf(28), days(item, 2025, 2))
        assertTrue(days(item, 2025, 3).isEmpty())
        assertEquals(listOf(29), days(item, 2028, 2))
    }

    @Test
    fun firstDayIsInclusive() {
        for (cadence in RenewalCadence.entries) {
            val item = plan(date(2027, 1, 29), cadence)
            assertTrue(days(item, 2026, 12).isEmpty())
            assertEquals(listOf(29), days(item, 2027, 1))
        }
    }

    @Test
    fun weeklyAcrossYear() {
        val item = plan(date(2026, 12, 25), RenewalCadence.WEEKLY)
        assertEquals(listOf(1, 8, 15, 22, 29), days(item, 2027, 1))
    }

    @Test
    fun daylightSaving() {
        val zone = ZoneId.of("America/New_York")
        val item = plan(date(2027, 3, 7), RenewalCadence.WEEKLY)
        assertEquals(listOf(7, 14, 21, 28), days(item, 2027, 3, zone))
        assertEquals(listOf(7, 14, 21, 28), days(item, 2027, 11, zone))
    }

    @Test
    fun remainingAmountIncludesToday() {
        val today = date(2027, 1, 12)
        val items = listOf(
            plan(date(2027, 1, 5)),
            plan(today, cents = 999L),
            plan(today, cents = 750L),
        )
        val page = RenewalMonth(date = today, today = today, config = calendar, plans = items)
        assertEquals(3, page.events.size)
        assertEquals(1749L, page.cents)
        assertEquals(1749L, page.total(on = today))
        assertEquals(2, page.grouped[today]!!.size)
    }

    @Test
    fun emptySixWeekMonth() {
        val now = date(2027, 8, 1)
        val page = RenewalMonth(date = now, today = now, config = calendar, plans = emptyList())
        assertEquals(42, page.dates.size)
        assertEquals(LocalDate.of(2027, 7, 26), page.dates.first())
        assertEquals(0L, page.cents)
    }

    @Test
    fun editorValidatesPrices() {
        val locale = Locale.US
        assertEquals(1235L, Renewal.parseCents("12.35", locale))
        assertNull(Renewal.parseCents("0", locale))
        assertNull(Renewal.parseCents("1.234", locale))
    }

    /**
     * Money-format expectation ported from the demo: the nine fictional
     * January plans sum to 11047 cents, displayed as "$110.47" in the US
     * locale that the demo (and its UI tests) assume.
     */
    @Test
    fun moneyMatchesDemoTotal() {
        assertEquals("$110.47", Renewal.money(11047L, Locale.US))
    }
}
