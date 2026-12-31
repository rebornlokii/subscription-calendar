package org.example.subscriptioncalendar.core

import java.text.Collator
import java.util.Locale

/**
 * Port of `RenewalOrder` in RenewalList.swift. `name` is localized with the
 * app locale (Swift uses `localizedStandardCompare` for names; approximated
 * with a locale [Collator]).
 */
enum class RenewalOrder(val label: String) {
    BY_DATE("By date"),
    BY_PRICE("By price"),
    BY_NAME("By name");

    fun sorted(items: List<RenewalOccurrence>, locale: Locale = Locale.getDefault()): List<RenewalOccurrence> =
        when (this) {
            BY_DATE -> items
            BY_PRICE -> items.sortedByDescending { it.renewal.cents }
            BY_NAME -> {
                val collator = Collator.getInstance(locale)
                items.sortedWith { a, b -> collator.compare(a.renewal.name, b.renewal.name) }
            }
        }
}
