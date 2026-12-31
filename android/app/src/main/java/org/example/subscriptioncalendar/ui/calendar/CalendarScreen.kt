package org.example.subscriptioncalendar.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseIn
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.hint
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import org.example.subscriptioncalendar.core.Renewal
import org.example.subscriptioncalendar.core.RenewalMonth
import org.example.subscriptioncalendar.core.RenewalOrder
import org.example.subscriptioncalendar.core.SubscriptionReview
import org.example.subscriptioncalendar.ui.components.SharedDayCard
import org.example.subscriptioncalendar.ui.theme.AutoShrinkText
import org.example.subscriptioncalendar.ui.theme.LocalCalendarColors
import org.example.subscriptioncalendar.ui.theme.LocalReduceMotion
import org.example.subscriptioncalendar.ui.theme.TactileButton
import org.example.subscriptioncalendar.ui.theme.Type
import java.time.LocalDate
import kotlin.math.min

/**
 * Port of `CalendarScreen`: the subscriptions screen. The paper stays
 * stationary while the list scrolls; short viewports and larger type fall
 * back to a single scroll surface so every row stays reachable. Days with
 * several renewals open the shared day card over the calendar instead of a
 * sheet.
 */
@Composable
fun CalendarScreen(
    month: RenewalMonth,
    plans: List<Renewal>,
    review: SubscriptionReview,
    sort: RenewalOrder,
    onSortChange: (RenewalOrder) -> Unit,
    onSummary: () -> Unit,
    onSelect: (LocalDate) -> Unit,
    onDay: (LocalDate) -> Unit,
    onEdit: (Renewal) -> Unit,
    onAdd: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalCalendarColors.current
    var sharedDate by remember { mutableStateOf<LocalDate?>(null) }
    var anchors by remember { mutableStateOf<Map<LocalDate, Offset>>(emptyMap()) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }

    // Swift wraps everything in withAnimation(.easeOut 0.18) here; the
    // AnimatedVisibility below provides the fade for the shared day card.
    fun showSharedDay(date: LocalDate) {
        sharedDate = date
    }

    Box(
        modifier
            .fillMaxSize()
            .background(colors.canvas)
            .onGloballyPositioned { coordinates ->
                rootSize = coordinates.size
                rootOrigin = coordinates.boundsInRoot().topLeft
            },
    ) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            val room = maxHeight
            val fontScale = LocalDensity.current.fontScale
            val pinned = room >= 680.dp && fontScale <= 1.35f
            val compact = room < 750.dp
            val inset = minOf(24.dp, maxOf(10.dp, (maxWidth - 342.dp) / 2f))

            CompositionLocalProvider(LocalContentColor provides colors.ink) {
                Column(
                    Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = 540.dp)
                        .fillMaxWidth()
                        .fillMaxHeight(),
                ) {
                    NavigationHeader(
                        onAdd = { onAdd(if (month.current) month.today else month.first) },
                    )

                    if (pinned) {
                        Heading(
                            compact = compact,
                            month = month,
                            plans = plans,
                            review = review,
                            highlightedDate = sharedDate,
                            onSummary = onSummary,
                            onSelect = onSelect,
                            onDay = { date ->
                                if ((month.grouped[date]?.size ?: 0) > 1) {
                                    showSharedDay(date)
                                } else {
                                    onDay(date)
                                }
                            },
                            onAnchorChanged = { date, center -> anchors = anchors + (date to center) },
                            modifier = Modifier
                                .padding(horizontal = inset)
                                .zIndex(1f),
                        )
                        RenewalList(
                            month = month,
                            review = review,
                            sort = sort,
                            onSortChange = onSortChange,
                            pinned = true,
                            onEdit = onEdit,
                            onAdd = { onAdd(if (month.current) month.today else month.first) },
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = inset + 1.dp),
                        )
                    } else {
                        Column(
                            Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = inset)
                                .padding(bottom = 24.dp),
                        ) {
                            Heading(
                                compact = true,
                                month = month,
                                plans = plans,
                                review = review,
                                highlightedDate = sharedDate,
                                onSummary = onSummary,
                                onSelect = onSelect,
                                onDay = { date ->
                                    if ((month.grouped[date]?.size ?: 0) > 1) {
                                        showSharedDay(date)
                                    } else {
                                        onDay(date)
                                    }
                                },
                                onAnchorChanged = { date, center -> anchors = anchors + (date to center) },
                                modifier = Modifier.zIndex(1f),
                            )
                            RenewalList(
                                month = month,
                                review = review,
                                sort = sort,
                                onSortChange = onSortChange,
                                pinned = false,
                                onEdit = onEdit,
                                onAdd = { onAdd(if (month.current) month.today else month.first) },
                                modifier = Modifier.padding(horizontal = 1.dp),
                            )
                        }
                    }
                }
            }
        }

        LaunchedEffect(month.first, plans) {
            // Dismiss any open shared card when the page or the plans change.
            // Anchors are keyed by date and refreshed by each day cell's
            // onGloballyPositioned, so clearing them here could race the
            // first layout pass and leave the card without a position.
            sharedDate = null
        }

        AnimatedVisibility(
            visible = sharedDate != null,
            enter = fadeIn(tween(180, easing = EaseOut)),
            exit = fadeOut(tween(180, easing = EaseOut)),
        ) {
            val date = sharedDate
            val center = date?.let { anchors[it] }
            if (date != null && center != null) {
                SharedDayCard(
                    date = date,
                    month = month,
                    review = review,
                    center = center - rootOrigin,
                    size = Size(rootSize.width.toFloat(), rootSize.height.toFloat()),
                    onEdit = { plan ->
                        sharedDate = null
                        if (plan != null) {
                            onEdit(plan)
                        } else {
                            onAdd(date)
                        }
                    },
                    onDismiss = { sharedDate = null },
                )
            }
        }
    }
}

/**
 * Port of the `navigation` bar: the centered "Subscriptions" heading with the
 * add button trailing. The bar keeps the canvas color so the page's curl can
 * pass underneath it. Material icons cannot carry a font weight, so the plus
 * glyph stands in for the `.medium, design: .rounded` system symbol.
 */
@Composable
private fun NavigationHeader(onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalCalendarColors.current
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .zIndex(2f)
            .background(colors.canvas),
    ) {
        AutoShrinkText(
            text = "Subscriptions",
            style = Type.semibold(20, -0.32f),
            minScale = 0.70f,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 56.dp)
                .semantics { heading() },
        )
        TactileButton(
            onClick = onAdd,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(horizontal = 10.dp)
                .size(44.dp)
                .semantics { contentDescription = "Add subscription" }
                .testTag("subscriptions.add"),
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                tint = colors.control,
                modifier = Modifier.size(21.dp),
            )
        }
    }
}

/**
 * Port of `heading(compact:)`: the rolling month total with its caption
 * above the calendar page. Tapping the block opens the month summary.
 */
@Composable
private fun Heading(
    compact: Boolean,
    month: RenewalMonth,
    plans: List<Renewal>,
    review: SubscriptionReview,
    highlightedDate: LocalDate?,
    onSummary: () -> Unit,
    onSelect: (LocalDate) -> Unit,
    onDay: (LocalDate) -> Unit,
    onAnchorChanged: (LocalDate, Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalCalendarColors.current
    Column(
        modifier.padding(bottom = if (compact) 16.dp else 28.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 22.dp else 40.dp),
    ) {
        Column(
            Modifier
                .padding(top = if (compact) 9.dp else 19.dp)
                .clickable(role = Role.Button, onClick = onSummary)
                .semantics {
                    contentDescription = "${month.caption}, ${Renewal.money(month.cents)}"
                    hint = "View the full month and category totals"
                }
                .testTag("subscriptions.total"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                Modifier
                    .height(60.dp)
                    .offset(y = 1.15.dp),
                contentAlignment = Alignment.Center,
            ) {
                CalendarTotal(
                    amountCents = month.cents,
                    // Swift's .frame(height: 60) doesn't clip a taller child;
                    // unbounded wrapping keeps the digits centered instead.
                    modifier = Modifier.wrapContentHeight(
                        align = Alignment.CenterVertically,
                        unbounded = true,
                    ),
                )
            }
            AnimatedContent(
                targetState = month.caption,
                transitionSpec = {
                    (fadeIn(tween(140, delayMillis = 140, easing = EaseIn)) togetherWith
                        fadeOut(tween(140, easing = EaseOut)))
                },
                contentAlignment = Alignment.TopCenter,
                label = "caption",
            ) { caption ->
                Text(
                    caption,
                    style = Type.regular(15, -0.02f),
                    color = colors.detail,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 20.dp),
                )
            }
        }
        SubscriptionCalendarView(
            month = month,
            plans = plans,
            review = review,
            highlightedDate = highlightedDate,
            onMonthChange = onSelect,
            onDay = onDay,
            onAnchorChanged = onAnchorChanged,
        )
    }
}

/**
 * Port of the private `CalendarTotal`: roll only the changing places. The
 * currency mark, separator and any unchanged digits remain crisp while their
 * neighbors move. The overlapping per-character row is used when it fits;
 * otherwise the whole amount shrinks toward 0.30.
 */
@Composable
private fun CalendarTotal(amountCents: Long, modifier: Modifier = Modifier) {
    val colors = LocalCalendarColors.current
    val reduceMotion = LocalReduceMotion.current
    val formatted = Renewal.money(amountCents)
    BoxWithConstraints(modifier) {
        val textMeasurer = rememberTextMeasurer()
        val density = LocalDensity.current
        val style = Type.semibold(49)
        val charWidths = remember(formatted, density) {
            formatted.map { character ->
                textMeasurer.measure(AnnotatedString(character.toString()), style).size.width
            }
        }
        val overlap = with(density) { 1.15.dp.roundToPx() }
        val rowWidth = charWidths.sum() - (charWidths.size - 1) * overlap
        if (rowWidth <= with(density) { maxWidth.toPx() }) {
            Row(
                horizontalArrangement = Arrangement.spacedBy((-1.15).dp),
                modifier = Modifier.clipToBounds(),
            ) {
                formatted.forEachIndexed { index, character ->
                    RollingChar(character, index, colors.ink, reduceMotion)
                }
            }
        } else {
            AutoShrinkText(formatted, style, minScale = 0.30f)
        }
    }
}

/**
 * One rolling digit. With Reduce Motion it crossfades; otherwise the new
 * glyph pushes in from the bottom while the old one slides out the top,
 * staggered by position like Swift's `.push(from: .bottom)` with the
 * `.easeInOut(0.26).delay(min(index, 6) * 0.021)` animation.
 */
@Composable
private fun RollingChar(
    character: Char,
    index: Int,
    color: Color,
    reduceMotion: Boolean,
) {
    AnimatedContent(
        targetState = character,
        transitionSpec = {
            if (reduceMotion) {
                (fadeIn(tween(120, easing = EaseInOut)) togetherWith
                    fadeOut(tween(120, easing = EaseInOut)))
            } else {
                val delay = min(index, 6) * 21
                (slideInVertically(
                    animationSpec = tween(260, delayMillis = delay, easing = EaseInOut),
                    initialOffsetY = { it },
                ) + fadeIn(tween(260, delayMillis = delay, easing = EaseInOut))) togetherWith
                    (slideOutVertically(
                        animationSpec = tween(260, delayMillis = delay, easing = EaseInOut),
                        targetOffsetY = { -it },
                    ) + fadeOut(tween(260, delayMillis = delay, easing = EaseInOut)))
            }
        },
        label = "rolling-char",
    ) { current ->
        Text(current.toString(), style = Type.semibold(49), color = color)
    }
}
