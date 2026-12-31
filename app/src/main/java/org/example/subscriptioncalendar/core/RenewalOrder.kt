package org.example.subscriptioncalendar.core

import java.text.Collator
import java.util.Locale

/**
 * Sort orders for the upcoming-renewal list. Name ordering is localized with
 * a locale-aware [Collator].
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
