package org.example.subscriptioncalendar.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import org.example.subscriptioncalendar.core.Renewal
import org.example.subscriptioncalendar.core.RenewalMonth
import org.example.subscriptioncalendar.core.RenewalOccurrence
import org.example.subscriptioncalendar.core.SubscriptionReview
import org.example.subscriptioncalendar.ui.theme.AutoShrinkText
import org.example.subscriptioncalendar.ui.theme.LocalCalendarColors
import org.example.subscriptioncalendar.ui.theme.TactileButton
import org.example.subscriptioncalendar.ui.theme.Type
import org.example.subscriptioncalendar.ui.theme.rememberIsAccessibilityText

/**
 * Port of `SharedDayCard` in SharedDayCard.swift: the anchored popover shown
 * for a day with several renewals. The card is placed around the tapped day
 * cell in the CalendarScreen's coordinate space.
 *
 * @param date the day the card describes.
 * @param month the month page currently printed.
 * @param review deterministic, offline icon resolution.
 * @param center the day-cell center in px, relative to the CalendarScreen root.
 * @param size the CalendarScreen root's size in px.
 * @param onEdit opens the editor; a null argument means "add on this date".
 * @param onDismiss closes the card.
 */
@Composable
fun SharedDayCard(
    date: LocalDate,
    month: RenewalMonth,
    review: SubscriptionReview,
    center: Offset,
    size: Size,
    onEdit: (Renewal?) -> Unit,
    onDismiss: () -> Unit,
) {
    val density = LocalDensity.current
    val colors = LocalCalendarColors.current
    val dark = isSystemInDarkTheme()
    val fontScale = density.fontScale

    val items = month.grouped[date].orEmpty()

    // Swift: @ScaledMetric rowHeight 44 and headingHeight 50, plus a raw 16pt.
    val headingHeightPx = with(density) { (50.dp * fontScale).toPx() }
    val rowHeightPx = with(density) { (44.dp * fontScale).toPx() }
    val preferredHeight = headingHeightPx + with(density) { 16.dp.toPx() } + rowHeightPx * items.size

    val placement = SharedDayPlacement(density, size, center, preferredHeight)
    val frame = placement.frame
    val bubbleShape = DayBubbleShape(placement.stemX, placement.above)
    val fits = frame.height >= preferredHeight

    // The system back gesture plays the escape action from the Swift source.
    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .size(
                width = with(density) { size.width.toDp() },
                height = with(density) { size.height.toDp() },
            )
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction(label = "Dismiss") { onDismiss(); true },
                )
            },
    ) {
        // Scrim: tapping anywhere outside the card dismisses it.
        val interactionSource = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (dark) 0.45f else 0.126f))
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onDismiss,
                )
                .clearAndSetSemantics { },
        )

        // The paper card, anchored to the day cell through the bubble tail.
        Box(
            modifier = Modifier
                .absoluteOffset { IntOffset(frame.left.roundToInt(), frame.top.roundToInt()) }
                .size(
                    width = with(density) { frame.width.toDp() },
                    height = with(density) { frame.height.toDp() },
                ),
            contentAlignment = if (placement.above) Alignment.BottomCenter else Alignment.TopCenter,
        ) {
            Box(
                modifier = Modifier
                    .width(with(density) { frame.width.toDp() })
                    .graphicsLayer {
                        shape = bubbleShape
                        shadowElevation = 16.dp.toPx()
                    }
                    .graphicsLayer {
                        shape = bubbleShape
                        shadowElevation = 3.dp.toPx()
                    }
                    .background(colors.paper, bubbleShape),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (fits) Modifier else Modifier.height(with(density) { frame.height.toDp() }))
                        .padding(horizontal = 18.dp),
                ) {
                    SharedDayHeader(date = date, month = month)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.55.dp)
                            .background(colors.edge),
                    )
                    if (fits) {
                        SharedDayRows(items = items, review = review, onEdit = onEdit)
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .testTag("subscriptions.dayList")
                                .padding(bottom = 10.dp)
                                .clipToBounds()
                                .verticalScroll(rememberScrollState()),
                        ) {
                            SharedDayRows(items = items, review = review, onEdit = onEdit)
                        }
                    }
                }
            }
        }

        // Add another subscription on this date, centered on the day cell.
        TactileButton(
            onClick = { onEdit(null) },
            modifier = Modifier
                .absoluteOffset {
                    IntOffset(
                        center.x.roundToInt() - 22.dp.roundToPx(),
                        center.y.roundToInt() - 22.dp.roundToPx(),
                    )
                }
                .size(44.dp)
                .clip(CircleShape)
                .testTag("subscriptions.addOnDay"),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clearAndSetSemantics {
                        contentDescription = "Add another subscription on this date"
                        role = Role.Button
                        onClick(label = "Add another subscription on this date") { onEdit(null); true }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(colors.ink, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = date.dayOfMonth.toString(),
                        style = Type.semibold(16),
                        color = colors.paper,
                    )
                }
            }
        }
    }
}

/**
 * The card's header: the date and the day's total, merged into a single
 * header element. Like the sheet title in SubscriptionDaySheet.swift, the
 * year is appended when the date does not fall in today's year.
 */
@Composable
private fun SharedDayHeader(date: LocalDate, month: RenewalMonth) {
    val colors = LocalCalendarColors.current
    val density = LocalDensity.current
    val headingHeight = 50.dp * density.fontScale
    val stacked = rememberIsAccessibilityText()
    val sameYear = date.year == month.today.year
    val dateText = date.format(
        if (sameYear) month.config.formatters.monthDay else month.config.formatters.monthDayYear,
    )
    val totalText = Renewal.money(month.total(date))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = headingHeight)
            .testTag("subscriptions.dayTotal")
            .semantics(mergeDescendants = true) {
                contentDescription = "$dateText, $totalText"
                heading()
            },
        contentAlignment = Alignment.Center,
    ) {
        if (stacked) {
            Column(
                modifier = Modifier.offset(y = 0.8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(text = dateText, style = Type.semibold(18, -0.38f), color = colors.ink)
                AutoShrinkText(
                    text = totalText,
                    style = Type.semibold(20, -0.35f).copy(color = colors.ink),
                    minScale = 0.55f,
                )
            }
        } else {
            Row(modifier = Modifier.offset(y = 0.8.dp)) {
                Text(text = dateText, style = Type.semibold(18, -0.38f), color = colors.ink)
                AutoShrinkText(
                    text = totalText,
                    style = Type.semibold(20, -0.35f).copy(color = colors.ink, textAlign = TextAlign.End),
                    minScale = 0.55f,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
        }
    }
}

/** The day's renewals, each opening its editor when tapped. */
@Composable
private fun SharedDayRows(
    items: List<RenewalOccurrence>,
    review: SubscriptionReview,
    onEdit: (Renewal?) -> Unit,
) {
    val colors = LocalCalendarColors.current
    val rowHeight = 44.dp * LocalDensity.current.fontScale
    val stacked = rememberIsAccessibilityText()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
    ) {
        for (occurrence in items) {
            val plan = occurrence.renewal
            val price = Renewal.money(plan.cents)
            TactileButton(
                onClick = { onEdit(plan) },
                modifier = Modifier.testTag("subscriptions.schedule"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = rowHeight)
                        .clearAndSetSemantics {
                            contentDescription = listOf(plan.name, price).joinToString(", ")
                            role = Role.Button
                            onClick(label = "Edit subscription") { onEdit(plan); true }
                        },
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SubscriptionIcon(name = plan.name, size = 30.dp, category = review.icon(plan))
                    if (stacked) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Text(
                                text = plan.name,
                                style = Type.medium(17, -0.25f),
                                color = colors.ink,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            MinScaleText(
                                text = price,
                                style = Type.regular(17, -0.08f).copy(color = colors.menuText),
                                minScale = 0.6f,
                            )
                        }
                    } else {
                        Text(
                            text = plan.name,
                            style = Type.medium(17, -0.25f),
                            color = colors.ink,
                            modifier = Modifier.weight(1f),
                        )
                        MinScaleText(
                            text = price,
                            style = Type.regular(17, -0.08f).copy(color = colors.menuText),
                            minScale = 0.6f,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Port of `SharedDayPlacement`: resolves where the card goes around the
 * tapped day cell. All inputs and outputs are in px.
 */
private class SharedDayPlacement(
    density: Density,
    size: Size,
    center: Offset,
    preferredHeight: Float,
) {
    val above: Boolean
    val stemX: Float
    val frame: Rect

    init {
        fun px(value: Dp): Float = with(density) { value.toPx() }
        val gap = px(26.dp)
        val width = min(px(320.dp), size.width - px(16.dp))
        val upper = max(0f, center.y - gap - px(8.dp))
        val lower = max(0f, size.height - center.y - gap - px(8.dp))
        above = upper >= preferredHeight || upper >= lower
        // At the edges shift the card toward the cell, preserving enough
        // room between the stem and each rounded corner.
        val clearance = min(px(52.dp), width / 2f)
        val left = min(
            max((size.width - width) / 2f, center.x - width + clearance),
            center.x - clearance,
        )
        val x = max(px(8.dp), min(left, size.width - width - px(8.dp)))
        stemX = center.x - x
        val top = if (above) px(8.dp) else center.y + gap
        val height = if (above) upper else lower
        frame = Rect(left = x, top = top, right = x + width, bottom = top + height)
    }
}

/**
 * Port of `DayBubble`: a continuous silhouette that casts one shadow around
 * the card and its date tail. Geometry is in px; the tail's semicircle
 * centers on the day cell and flips up when the card hangs below it.
 */
private class DayBubbleShape(
    private val stemX: Float,
    private val above: Boolean,
) : Shape {

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        fun px(value: Dp): Float = with(density) { value.toPx() }

        val width = size.width
        val bottom = size.height
        val radius = px(23.dp)
        val gap = px(26.dp)
        val centerY = bottom + gap
        val stemHalf = min(stemX, width - stemX)
        val corner = max(px(3.dp), min(px(20.dp), stemHalf - radius - px(9.dp)))
        val shoulder = min(px(18.dp), stemHalf - radius - corner)
        val arcControl = px(13.dp)

        val path = Path()
        path.moveTo(corner, 0f)
        path.lineTo(width - corner, 0f)
        path.quadraticBezierTo(width, 0f, width, corner)
        path.lineTo(width, bottom - corner)
        path.quadraticBezierTo(width, bottom, width - corner, bottom)
        path.lineTo(stemX + radius + shoulder, bottom)
        path.cubicTo(
            stemX + radius, bottom,
            stemX + radius, centerY - arcControl,
            stemX + radius, centerY,
        )
        path.arcTo(
            rect = Rect(stemX - radius, centerY - radius, stemX + radius, centerY + radius),
            startAngleDegrees = 0f,
            sweepAngleDegrees = 180f,
            forceMoveTo = false,
        )
        path.cubicTo(
            stemX - radius, centerY - arcControl,
            stemX - radius, bottom,
            stemX - radius - shoulder, bottom,
        )
        path.lineTo(corner, bottom)
        path.quadraticBezierTo(0f, bottom, 0f, bottom - corner)
        path.lineTo(0f, corner)
        path.quadraticBezierTo(0f, 0f, corner, 0f)
        path.close()
        if (!above) {
            path.transform(Matrix().apply {
                translate(0f, bottom)
                scale(1f, -1f)
            })
        }
        return Outline.Generic(path)
    }
}
