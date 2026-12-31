package org.example.subscriptioncalendar.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.materialglass.glass.GlassConfig
import com.materialglass.glass.GlassEffect
import com.materialglass.glass.glass
import org.example.subscriptioncalendar.core.Renewal
import org.example.subscriptioncalendar.core.RenewalMonth
import org.example.subscriptioncalendar.core.RenewalOrder
import org.example.subscriptioncalendar.core.SubscriptionReview
import org.example.subscriptioncalendar.ui.components.SubscriptionRow
import org.example.subscriptioncalendar.ui.theme.CapsuleShape
import org.example.subscriptioncalendar.ui.theme.LocalCalendarColors
import org.example.subscriptioncalendar.ui.theme.LocalReduceMotion
import org.example.subscriptioncalendar.ui.theme.TactileButton
import org.example.subscriptioncalendar.ui.theme.Type
import org.example.subscriptioncalendar.ui.theme.rememberIsAccessibilityText
import java.time.LocalDate

/**
 * The look of the Swift edge fade: `.fill(.ultraThinMaterial)` overlaid with
 * the canvas color at 0.75, masked by a gradient. Rendered by the vendored
 * glass engine instead, with a plain gradient on top softening the strip.
 */
private val FrostedEdge = GlassConfig(
    bevelWidth = 4.dp,
    extrusion = 1.dp,
    strength = 10f,
    aberration = 4f,
    blurRadius = 3.dp,
)

/**
 * Port of the pinned list's `.padding(.bottom, -7)`: the list region reports
 * seven points more than it shows, so the clipped scroll area can extend
 * under the content that follows it.
 */
private fun Modifier.bottomEdgeExtension(): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        layout(placeable.width, placeable.height + 7.dp.roundToPx()) { placeable.place(0, 0) }
    }

/**
 * Port of `RenewalList`: the "Upcoming" heading with its sort menu and the
 * month's outstanding rows. Pinned lists scroll on their own with frosted
 * edges fading the rows under the surrounding canvas; short screens get the
 * same rows inline in the page's scroll.
 */
@Composable
fun RenewalList(
    month: RenewalMonth,
    review: SubscriptionReview,
    sort: RenewalOrder,
    onSortChange: (RenewalOrder) -> Unit,
    pinned: Boolean,
    onEdit: (Renewal) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalCalendarColors.current
    val reduceMotion = LocalReduceMotion.current
    val accessibilityText = rememberIsAccessibilityText()
    val rows = sort.sorted(month.outstanding, month.config.locale)

    Column(
        modifier
            .fillMaxWidth()
            // Swift: .animation(.easeInOut(duration: reduceMotion ? 0.12 : 0.26), value: month.first)
            .animateContentSize(
                tween(durationMillis = if (reduceMotion) 120 else 260, easing = EaseInOut),
            ),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        // Swift switches AnyLayout to a stack for accessibility text sizes.
        if (accessibilityText) {
            Column(
                Modifier.heightIn(min = 44.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                HeaderText(month)
                if (rows.size > 1) SortMenu(sort, onSortChange)
            }
        } else {
            Row(
                Modifier.heightIn(min = 44.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HeaderText(month, Modifier.weight(1f))
                if (rows.size > 1) SortMenu(sort, onSortChange)
            }
        }

        if (pinned) {
            // A new month crossfades over 0.26s (Swift .id(month.first),
            // .transition(.opacity)); the list state is remembered per month,
            // so every month starts scrolled to the top like on iOS.
            AnimatedContent(
                targetState = month.first,
                transitionSpec = {
                    (fadeIn(tween(260, easing = EaseInOut)) togetherWith
                        fadeOut(tween(260, easing = EaseInOut)))
                },
                label = "upcoming-month",
                modifier = Modifier.weight(1f),
            ) {
                val listState = rememberLazyListState()
                GlassEffect(Modifier.fillMaxSize()) {
                    Box(
                        Modifier
                            .bottomEdgeExtension()
                            .fillMaxSize()
                            .clipToBounds(),
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("subscriptions.upcoming"),
                        ) {
                            if (rows.isEmpty()) {
                                item(key = "empty") { EmptyEntry(month, onAdd) }
                            } else {
                                items(rows, key = { it.key }) { item ->
                                    SubscriptionRow(
                                        plan = item.renewal,
                                        detail = dateDescription(month, item.date),
                                        review = review,
                                        modifier = Modifier.animateItem(),
                                        onClick = { onEdit(item.renewal) },
                                    )
                                }
                            }
                        }
                        if (listState.canScrollBackward) {
                            Box(
                                Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .height(14.dp)
                                    .glass(config = FrostedEdge, tint = colors.canvas.copy(alpha = 0.75f)),
                            )
                            Box(
                                Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .height(14.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(colors.canvas.copy(alpha = 0.75f), Color.Transparent),
                                        ),
                                    ),
                            )
                        }
                        if (listState.canScrollForward) {
                            Box(
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(14.dp)
                                    .glass(config = FrostedEdge, tint = colors.canvas.copy(alpha = 0.75f)),
                            )
                            Box(
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(14.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, colors.canvas.copy(alpha = 0.75f)),
                                        ),
                                    ),
                            )
                        }
                    }
                }
            }
        } else {
            // Sorting fades the rows in place (Swift .smooth(duration: 0.32)
            // on the entries).
            AnimatedContent(
                targetState = sort,
                transitionSpec = {
                    (fadeIn(tween(320, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(320, easing = FastOutSlowInEasing)))
                },
                label = "sort-order",
            ) { order ->
                val currentRows = order.sorted(month.outstanding, month.config.locale)
                if (currentRows.isEmpty()) {
                    EmptyEntry(month, onAdd)
                } else {
                    Column {
                        currentRows.forEach { item ->
                            SubscriptionRow(
                                plan = item.renewal,
                                detail = dateDescription(month, item.date),
                                review = review,
                                onClick = { onEdit(item.renewal) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderText(month: RenewalMonth, modifier: Modifier = Modifier) {
    Text(
        text = if (month.past) "Scheduled" else "Upcoming",
        style = Type.semibold(20, -0.35f),
        color = LocalCalendarColors.current.ink,
        modifier = modifier.semantics { heading() },
    )
}

/**
 * The sort capsule (Swift `sortMenu`): the current order and a chevron in a
 * menu-tinted capsule, vertically centered inside a 44pt row, opening the
 * picker with a checkmark on the selected order.
 */
@Composable
private fun SortMenu(sort: RenewalOrder, onSortChange: (RenewalOrder) -> Unit) {
    val colors = LocalCalendarColors.current
    var expanded by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    Box(Modifier.heightIn(min = 44.dp), contentAlignment = Alignment.Center) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                ) { expanded = true }
                .background(colors.menu, CapsuleShape)
                .heightIn(min = 29.dp)
                .padding(horizontal = 10.dp)
                .testTag("subscriptions.sort"),
        ) {
            Text(sort.label, style = Type.semibold(13, -0.14f), color = colors.menuText)
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = colors.menuText,
                modifier = Modifier.size(10.dp),
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = colors.menu,
            shape = RoundedCornerShape(14.dp),
        ) {
            RenewalOrder.entries.forEach { order ->
                DropdownMenuItem(
                    text = { Text(order.label, style = Type.regular(15), color = colors.ink) },
                    trailingIcon = {
                        if (order == sort) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = colors.ink,
                            )
                        }
                    },
                    onClick = {
                        expanded = false
                        onSortChange(order)
                    },
                )
            }
        }
    }
}

/**
 * Port of the empty entries: a note when the month still has scheduled
 * renewals that are all paid, and the full-width "Add a subscription" call
 * to action in a menu-tinted capsule.
 */
@Composable
private fun EmptyEntry(month: RenewalMonth, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalCalendarColors.current
    Column(modifier) {
        if (month.events.isNotEmpty()) {
            Text(
                text = "No more renewals this month",
                style = Type.regular(15),
                color = colors.detail,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
            )
        }
        TactileButton(
            onClick = onAdd,
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.menu, RoundedCornerShape(50))
                .testTag("subscriptions.addEmpty"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.AddCircle,
                    contentDescription = null,
                    tint = colors.control,
                    modifier = Modifier.size(17.dp),
                )
                Text("Add a subscription", style = Type.semibold(16), color = colors.ink)
            }
        }
    }
}

/**
 * Port of `dateDescription(_:)`: "Today, Jan 1", "Tomorrow, Jan 1" or the
 * wide weekday with the abbreviated month and day.
 */
private fun dateDescription(month: RenewalMonth, date: LocalDate): String {
    val formatters = month.config.formatters
    val day = "${date.format(formatters.monthAbbrev)} ${date.dayOfMonth}"
    if (date == month.today) return "Today, $day"
    if (date == month.today.plusDays(1)) return "Tomorrow, $day"
    return "${date.format(formatters.weekdayWide)}, $day"
}
