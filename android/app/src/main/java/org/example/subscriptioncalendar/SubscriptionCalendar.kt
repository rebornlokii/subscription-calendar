package org.example.subscriptioncalendar

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import org.example.subscriptioncalendar.ui.RenewalCalendar

/**
 * A session-only calendar. Create a new view identity to start another
 * session. Port of `SubscriptionCalendar` in SubscriptionCalendar.swift: with
 * sample data, the calendar opens January 2027 from a fixed December
 * reference day; without, it opens the current month. The rounded font
 * design and ink tint from the Swift view are provided app-wide by
 * [org.example.subscriptioncalendar.ui.theme.CalendarTheme].
 */
@Composable
fun SubscriptionCalendar(sampleData: Boolean = false, modifier: Modifier = Modifier) {
    val vm: CalendarViewModel = viewModel(
        key = if (sampleData) "sample" else "session",
    ) { CalendarViewModel(sampleData) }
    RenewalCalendar(vm, modifier)
}
