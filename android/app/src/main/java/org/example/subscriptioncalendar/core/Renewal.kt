package org.example.subscriptioncalendar.core

import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Currency
import java.util.Locale
import kotlin.math.min

/** Port of `RenewalCadence` in Renewal.swift. */
enum class RenewalCadence(val rawName: String) {
    WEEKLY("weekly"),
    MONTHLY("monthly"),
    YEARLY("yearly");

    val displayName: String get() = rawName.replaceFirstChar { it.uppercase() }
}

/** Port of `RenewalKind` (build 8 category) in Renewal.swift. */
enum class RenewalKind(val rawName: String) {
    MEMBERSHIP("membership"),
    MUSIC("music"),
    FILM("film"),
    BOOKS("books"),
    FITNESS("fitness"),
    CLOUD("cloud"),
    TOOLS("tools"),
    HOME("home"),
    GAMES("games"),
    TRAVEL("travel");

    val displayName: String get() = rawName.replaceFirstChar { it.uppercase() }
}

/**
 * Port of `Renewal` in Renewal.swift: a named subscription with a price in
 * cents, an anchor day and a cadence. The build 8 `kind` is kept intact
 * alongside the newer `iconKey`.
 */
data class Renewal(
    val id: java.util.UUID,
    val name: String,
    val cents: Long,
    val start: BillingDay,
    val cadence: RenewalCadence,
    val kind: RenewalKind,
    // Build 8 has only kind. Keep that field intact when adding user-selected icons.
    val iconKey: String? = null,
) {
    constructor(
        name: String,
        cents: Long,
        start: BillingDay,
        cadence: RenewalCadence = RenewalCadence.MONTHLY,
        kind: RenewalKind = RenewalKind.MEMBERSHIP,
    ) : this(java.util.UUID.randomUUID(), name.trim(), cents, start, cadence, kind)

    /** Swift `Decimal(cents) / 100`; kept as an exact decimal for formatting. */
    val price: BigDecimal get() = BigDecimal.valueOf(cents.toLong(), 2)

    val valid: Boolean
        get() = start.date() != null && cleanName(name) == name && cents in 1L..9_999_999_999L

    /**
     * The dates this renewal falls due within `[monthStart, end)`. Port of
     * `dates(in:calendar:)`: weekly anchors to the weekday of `start`, monthly
     * clamps to the month's last day, yearly only fires in `start`'s month.
     */
    fun datesIn(monthStart: LocalDate, end: LocalDate): List<LocalDate> {
        val anchor = start.date() ?: return emptyList()
        if (anchor >= end) return emptyList()
        if (cadence == RenewalCadence.WEEKLY) {
            val distance = ChronoUnit.DAYS.between(monthStart, anchor)
            val offset = if (distance >= 0) distance else (distance % 7 + 7) % 7
            val dates = mutableListOf<LocalDate>()
            var day = offset
            while (day < 31) {
                val date = monthStart.plusDays(day)
                if (date >= anchor && date < end) dates += date
                day += 7
            }
            return dates
        }
        if (cadence == RenewalCadence.YEARLY && monthStart.monthValue != start.month) return emptyList()
        val last = monthStart.lengthOfMonth()
        val due = monthStart.plusDays((min(start.day, last) - 1).toLong())
        if (due < anchor) return emptyList()
        return listOf(due)
    }

    companion object {
        /** Port of `cleanName`: 1 to 80 characters, one line, no control characters. */
        fun cleanName(name: String): String? {
            val clean = name.trim()
            if (clean.isEmpty() || clean.length > 80) return null
            if (clean.any { it.isNewline() }) return null
            if (clean.any { Character.isISOControl(it) }) return null
            return clean
        }

        /** Accept the local decimal separator, never a partially parsed amount. */
        fun parseCents(input: String, locale: Locale = Locale.getDefault()): Long? {
            val separator = DecimalFormatSymbols.getInstance(locale).decimalSeparator.toString()
            val amount = input.trim().replace(separator, ".")
            val parts = amount.split(".")
            if (parts.size !in 1..2 || parts[0].length > 8) return null
            val fraction = if (parts.size == 2) parts[1] else ""
            if (fraction.length > 2) return null
            val digits = parts[0] + fraction + "0".repeat(2 - fraction.length)
            var cents = 0L
            for (c in digits) {
                if (!c.isDigit()) return null
                val n = Character.getNumericValue(c)
                if (n !in 0..9) return null
                cents = cents * 10 + n.toLong()
            }
            return if (cents > 0L) cents else null
        }

        /** Swift `money(_:locale:)`: exact cents formatted as USD in `locale`. */
        fun money(cents: Long, locale: Locale = Locale.getDefault()): String {
            val format = NumberFormat.getCurrencyInstance(locale)
            format.currency = Currency.getInstance("USD")
            return format.format(BigDecimal.valueOf(cents.toLong(), 2))
        }

        /** Initial editor amount: `.number.grouping(.never).precision(.fractionLength(2))`. */
        fun amountText(cents: Long, locale: Locale = Locale.getDefault()): String {
            val format = DecimalFormat.getNumberInstance(locale).apply {
                isGroupingUsed = false
                minimumFractionDigits = 2
                maximumFractionDigits = 2
            }
            return format.format(BigDecimal.valueOf(cents.toLong(), 2))
        }
    }
}

/** Unicode scalars Swift considers newline in `cleanName` (`isNewline`). */
private fun Char.isNewline(): Boolean =
    this == '\n' || this == '\r' || this == '\u0085' || this == '\u2028' || this == '\u2029'

/** Port of `RenewalOccurrence`: one renewal falling due on one date. */
data class RenewalOccurrence(
    val renewal: Renewal,
    val date: LocalDate,
) {
    /** Swift identifies by (renewal id, date). */
    val key: String get() = "${renewal.id}-$date"
}
