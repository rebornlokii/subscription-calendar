package org.example.subscriptioncalendar

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import org.example.subscriptioncalendar.ui.RenewalCalendar

/**
 * The subscription renewal calendar.
 *
 * State is session-only and held in a keyed [CalendarViewModel], so a fresh
 * composition identity starts a new session. With [sampleData], the calendar
 * opens January 2027 from a fixed December 29, 2026 reference day; without
 * it, it opens the current month. Typography and the ink color scheme are
 * provided app-wide by
 * [org.example.subscriptioncalendar.ui.theme.CalendarTheme].
 */
@Composable
fun SubscriptionCalendar(sampleData: Boolean = false, modifier: Modifier = Modifier) {
    val vm: CalendarViewModel = viewModel(
        key = if (sampleData) "sample" else "session",
    ) { CalendarViewModel(sampleData) }
    RenewalCalendar(vm, modifier)
}
