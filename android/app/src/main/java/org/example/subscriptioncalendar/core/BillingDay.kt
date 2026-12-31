package org.example.subscriptioncalendar.core

import java.time.DateTimeException
import java.time.LocalDate

/**
 * A renewal is a local calendar day, independent of the time zone in which it
 * was entered. Port of `BillingDay` in Renewal.swift.
 */
data class BillingDay(val year: Int, val month: Int, val day: Int) {

    /**
     * The day as a [LocalDate], or null when the stored values do not name a
     * real date (Swift round-trips the components through the calendar; a
     * LocalDate simply refuses Feb 30 and friends).
     */
    fun date(): LocalDate? {
        if (year !in 1..9999 || month !in 1..12 || day !in 1..31) return null
        return try {
            LocalDate.of(year, month, day)
        } catch (_: DateTimeException) {
            null
        }
    }

    companion object {
        fun of(date: LocalDate): BillingDay = BillingDay(date.year, date.monthValue, date.dayOfMonth)
    }
}
