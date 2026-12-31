package org.example.subscriptioncalendar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.example.subscriptioncalendar.CalendarViewModel
import org.example.subscriptioncalendar.Route
import org.example.subscriptioncalendar.core.RenewalMonth
import org.example.subscriptioncalendar.data.RenewalStore
import org.example.subscriptioncalendar.ui.calendar.CalendarScreen
import org.example.subscriptioncalendar.ui.day.LocalDaySheetPop
import org.example.subscriptioncalendar.ui.day.SubscriptionDaySheet
import org.example.subscriptioncalendar.ui.editor.SubscriptionEditor
import org.example.subscriptioncalendar.ui.summary.MonthDetail
import org.example.subscriptioncalendar.ui.theme.LocalCalendarColors
import org.example.subscriptioncalendar.ui.theme.Type

/**
 * The calendar page plus every sheet the routes present. Port of
 * `RenewalCalendar` in RenewalCalendar.swift: the page recomputes from the
 * view model's state, `refresh()` runs on appear and on every resume (Swift:
 * `scenePhase == .active`) and on the day-change notification (approximated
 * with a one-minute poll, since Android has no `NSCalendarDayChanged`), and
 * each route presents as a modal sheet.
 */
@Composable
fun RenewalCalendar(vm: CalendarViewModel, modifier: Modifier = Modifier) {
    val colors = LocalCalendarColors.current
    val owner = LocalLifecycleOwner.current

    // Swift: onAppear + onChange(of: phase) where phase == .active.
    DisposableEffect(owner, vm) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.refresh()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    // Swift: .task listening for .NSCalendarDayChanged.
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            vm.refresh()
        }
    }

    val page = vm.month
    Box(modifier.fillMaxSize().background(colors.canvas)) {
        if (vm.store.unavailable) {
            CalendarUnavailable(vm.store)
        } else {
            CalendarScreen(
                month = page,
                plans = vm.store.plans,
                review = vm.review,
                sort = vm.sort,
                onSortChange = { vm.sort = it },
                onSummary = { vm.route = Route.Summary },
                onSelect = vm::select,
                onDay = { date ->
                    vm.route =
                        if (page.grouped[date] == null) {
                            Route.Editor(vm.draft(date))
                        } else {
                            Route.Day(date)
                        }
                },
                onEdit = { plan -> vm.route = Route.Editor(plan) },
                onAdd = { date -> vm.route = Route.Editor(vm.draft(date)) },
            )
        }
        // The content reads the captured `route`/`page`, so a dismissal never
        // swaps the sheet's contents mid-animation.
        vm.route?.let { route ->
            key(route) {
                RouteSheet(route, page, vm)
            }
        }
    }
}

/**
 * Port of the system `ContentUnavailableView`: the lock mark in a soft circle,
 * the headline, the explanation and one recovery action.
 */
@Composable
private fun CalendarUnavailable(store: RenewalStore) {
    val colors = LocalCalendarColors.current
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.size(64.dp).background(colors.menu, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.Lock,
                    contentDescription = null,
                    tint = colors.muted,
                    modifier = Modifier.size(30.dp),
                )
            }
            Text("Calendar unavailable", style = Type.semibold(17), color = colors.ink)
            Text(
                "We couldn’t read your saved subscriptions. No records have been replaced.",
                style = Type.regular(15),
                color = colors.detail,
                textAlign = TextAlign.Center,
            )
            TextButton(onClick = { store.reload() }) {
                Text("Try again", style = Type.semibold(17), color = colors.ink)
            }
        }
    }
}

/**
 * The modal sheet for [route]. iOS presents every route in a `NavigationStack`
 * sheet; a Material 3 modal sheet is the closest native equivalent, with the
 * sheet shape, canvas container and grabber standing in for the system chrome.
 */
@Composable
private fun RouteSheet(route: Route, page: RenewalMonth, vm: CalendarViewModel) {
    val colors = LocalCalendarColors.current
    val fontScale = LocalDensity.current.fontScale

    // iOS detents are [.height(510 edit/450 new), .large] for the editor and
    // [.large] for every other route; Material 3 sheets offer partial + full,
    // the closest native equivalent. The editor keeps the partial detent
    // unless the user's font scale would overflow the fixed heights, which
    // mirrors Swift's `type <= .large` check.
    val skipPartiallyExpanded = when (route) {
        is Route.Editor -> fontScale > 1.12f
        else -> true
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = skipPartiallyExpanded)
    val scope = rememberCoroutineScope()

    /** Hide the sheet, then run [after] once the animation settles. */
    val dismiss: ((() -> Unit) -> Unit) = { after ->
        scope.launch { sheetState.hide() }.invokeOnCompletion { after() }
    }

    ModalBottomSheet(
        onDismissRequest = { vm.route = null },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp),
        containerColor = colors.canvas,
        scrimColor = Color.Black.copy(alpha = 0.35f),
        dragHandle = { CalendarGrabber() },
    ) {
        when (route) {
            is Route.Day -> {
                val date = route.date
                SubscriptionDaySheet(
                    date = date,
                    month = page,
                    review = vm.review,
                    editor = { plan ->
                        SubscriptionEditor(
                            plan = plan,
                            store = vm.store,
                            config = vm.config,
                            review = vm.review,
                            pushed = true,
                            onFinished = { newDate ->
                                dismiss { vm.route = null; newDate?.let(vm::select) }
                            },
                            // The day sheet provides the pop action through the
                            // local below; it owns the pushed editor's stack.
                            onBack = LocalDaySheetPop.current,
                        )
                    },
                    onClose = { dismiss { vm.route = null } },
                )
            }
            is Route.Editor -> {
                SubscriptionEditor(
                    plan = route.plan,
                    store = vm.store,
                    config = vm.config,
                    review = vm.review,
                    pushed = false,
                    onFinished = { newDate ->
                        dismiss { vm.route = null; newDate?.let(vm::select) }
                    },
                )
            }
            Route.Summary -> {
                MonthDetail(
                    page = page,
                    onDone = { dismiss { vm.route = null } },
                )
            }
        }
    }
}

/** The presentation drag indicator (Swift `.presentationDragIndicator(.visible)`). */
@Composable
private fun CalendarGrabber() {
    val colors = LocalCalendarColors.current
    Box(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .width(36.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(colors.grabber),
        )
    }
}
