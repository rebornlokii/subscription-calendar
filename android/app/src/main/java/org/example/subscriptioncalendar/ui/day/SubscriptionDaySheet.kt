package org.example.subscriptioncalendar.ui.day

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.util.UUID
import org.example.subscriptioncalendar.core.BillingDay
import org.example.subscriptioncalendar.core.Renewal
import org.example.subscriptioncalendar.core.RenewalCadence
import org.example.subscriptioncalendar.core.RenewalKind
import org.example.subscriptioncalendar.core.RenewalMonth
import org.example.subscriptioncalendar.core.SubscriptionReview
import org.example.subscriptioncalendar.ui.components.CloseButton
import org.example.subscriptioncalendar.ui.components.SheetBar
import org.example.subscriptioncalendar.ui.components.SubscriptionRowLabel
import org.example.subscriptioncalendar.ui.components.calendarSurface
import org.example.subscriptioncalendar.ui.theme.LocalCalendarColors
import org.example.subscriptioncalendar.ui.theme.LocalReduceMotion
import org.example.subscriptioncalendar.ui.theme.TactileButton
import org.example.subscriptioncalendar.ui.theme.Type

/**
 * The day sheet owns its push stack, but the pushed editor composable is
 * supplied by the host (it needs the session store, which the sheet
 * deliberately doesn't hold). The sheet publishes the pop action through this
 * local around the pushed content, and the host's editor lambda hands it to
 * [org.example.subscriptioncalendar.ui.editor.SubscriptionEditor] as `onBack`,
 * so the editor's back arrow pops the push instead of the whole sheet.
 */
internal val LocalDaySheetPop = compositionLocalOf<(() -> Unit)?> { null }

/**
 * One calendar day: its renewals as paper cards plus an internal push stack
 * to the editor. Port of `SubscriptionDaySheet` in SubscriptionDaySheet.swift.
 * The sheet's title is "Today" on the reference day, otherwise the day with
 * the year appended whenever it falls outside today's year.
 */
@Composable
fun SubscriptionDaySheet(
    date: LocalDate,
    month: RenewalMonth,
    review: SubscriptionReview,
    editor: @Composable (Renewal) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalCalendarColors.current
    val reduceMotion = LocalReduceMotion.current
    var pushed by remember { mutableStateOf<Renewal?>(null) }
    val pop: () -> Unit = remember { { pushed = null } }

    // The system back gesture pops the pushed editor before it dismisses the sheet.
    BackHandler(enabled = pushed != null) { pushed = null }

    val title = if (date == month.today) {
        "Today"
    } else {
        val formatters = month.config.formatters
        val style = if (month.config.sameYear(date, month.today)) formatters.monthDay else formatters.monthDayYear
        date.format(style)
    }

    Box(modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = pushed,
            transitionSpec = daySheetTransition(reduceMotion),
            label = "day-sheet",
        ) { plan ->
            if (plan == null) {
                DayList(
                    title = title,
                    date = date,
                    month = month,
                    review = review,
                    onAdd = {
                        pushed = Renewal(
                            id = UUID.randomUUID(),
                            name = "",
                            cents = 0,
                            start = BillingDay.of(date),
                            cadence = RenewalCadence.MONTHLY,
                            kind = RenewalKind.MEMBERSHIP,
                            iconKey = "automatic",
                        )
                    },
                    onOpen = { pushed = it },
                    onClose = onClose,
                )
            } else {
                CompositionLocalProvider(LocalDaySheetPop provides pop) {
                    editor(plan)
                }
            }
        }
    }
}

/** The day's list: the bar with its add button, then the renewal cards. */
@Composable
private fun DayList(
    title: String,
    date: LocalDate,
    month: RenewalMonth,
    review: SubscriptionReview,
    onAdd: () -> Unit,
    onOpen: (Renewal) -> Unit,
    onClose: () -> Unit,
) {
    val colors = LocalCalendarColors.current
    Column(Modifier.fillMaxSize().background(colors.canvas)) {
        SheetBar(
            title = title,
            leading = {
                TactileButton(
                    onClick = onAdd,
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag("subscriptions.addOnDay")
                        .semantics { contentDescription = "Add on this date" },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = colors.control,
                        )
                        Text("Add on this date", style = Type.regular(17), color = colors.control)
                    }
                }
            },
            trailing = { CloseButton(onClose) },
        )
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            month.grouped[date].orEmpty().forEach { item ->
                TactileButton(
                    onClick = { onOpen(item.renewal) },
                    pressedScale = 1f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subscriptions.schedule")
                        .semantics {
                            contentDescription = "${item.renewal.name}, ${item.renewal.cadence.displayName}, " +
                                Renewal.money(item.renewal.cents, month.config.locale)
                        },
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .calendarSurface()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SubscriptionRowLabel(
                            plan = item.renewal,
                            detail = item.renewal.cadence.displayName,
                            review = review,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            Icons.Filled.ChevronRight,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = colors.muted,
                        )
                    }
                }
            }
        }
    }
}

/**
 * The iOS NavigationStack push: the incoming page slides in from the trailing
 * edge while the outgoing page parallaxes out by a third of the width; pops
 * mirror it. Reduce Motion falls back to a plain cross-fade.
 */
private fun daySheetTransition(reduceMotion: Boolean): AnimatedContentTransitionScope<Renewal?>.() -> ContentTransform = {
    if (reduceMotion) {
        fadeIn(tween(350)) togetherWith fadeOut(tween(350))
    } else if (targetState != null) {
        (slideInHorizontally(tween(350, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(350))) togetherWith
            (slideOutHorizontally(tween(350)) { -it / 3 } + fadeOut(tween(350)))
    } else {
        (slideInHorizontally(tween(350, easing = FastOutSlowInEasing)) { -it / 3 } + fadeIn(tween(350))) togetherWith
            (slideOutHorizontally(tween(350)) { it } + fadeOut(tween(350)))
    }
}
