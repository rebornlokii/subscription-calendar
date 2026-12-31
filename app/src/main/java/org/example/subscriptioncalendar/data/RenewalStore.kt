package org.example.subscriptioncalendar.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.example.subscriptioncalendar.core.Renewal
import java.util.UUID

/** Failures raised by [RenewalStore] mutations. */
sealed class RenewalStoreFailure : Exception() {
    data object InvalidEntry : RenewalStoreFailure()
    data object MissingEntry : RenewalStoreFailure()
}

/**
 * Session-only storage for renewals. The host app supplies persistence
 * separately. [plans] is Compose state, so every screen observing it
 * recomposes when the list changes.
 */
class RenewalStore(initial: List<Renewal>) {
    var plans: List<Renewal> by mutableStateOf(initial)
        private set

    val unavailable = false

    fun reload() {} // Session-only store: there is no persistent backing file to reload.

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
