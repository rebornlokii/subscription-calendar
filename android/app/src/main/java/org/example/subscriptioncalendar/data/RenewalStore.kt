package org.example.subscriptioncalendar.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.example.subscriptioncalendar.core.Renewal
import java.util.UUID

/** Port of `RenewalStore.Failure`. */
sealed class RenewalStoreFailure : Exception() {
    data object InvalidEntry : RenewalStoreFailure()
    data object MissingEntry : RenewalStoreFailure()
}

/**
 * Session storage for the demo. The host app supplies persistence separately.
 * Port of `RenewalStore` in RenewalStore.swift: `plans` is Compose state so
 * every screen observing it redraws, like Swift's `@Observable`.
 */
class RenewalStore(initial: List<Renewal>) {
    var plans: List<Renewal> by mutableStateOf(initial)
        private set

    val unavailable = false

    fun reload() {} // No backing file in this target.

    fun add(plan: Renewal) {
        if (!plan.valid || plans.any { it.id == plan.id }) throw RenewalStoreFailure.InvalidEntry
        plans = plans + plan
    }

    fun edit(plan: Renewal) {
        if (!plan.valid) throw RenewalStoreFailure.InvalidEntry
        val index = plans.indexOfFirst { it.id == plan.id }
        if (index < 0) throw RenewalStoreFailure.MissingEntry
        plans = plans.toMutableList().also { it[index] = plan }
    }

    fun remove(id: UUID) {
        val index = plans.indexOfFirst { it.id == id }
        if (index < 0) throw RenewalStoreFailure.MissingEntry
        plans = plans.filterIndexed { i, _ -> i != index }
    }
}
