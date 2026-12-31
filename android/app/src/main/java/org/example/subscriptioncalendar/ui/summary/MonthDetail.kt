package org.example.subscriptioncalendar.ui.summary

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.FrontHand
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.example.subscriptioncalendar.core.Renewal
import org.example.subscriptioncalendar.core.RenewalMonth
import org.example.subscriptioncalendar.core.SubscriptionReview
import org.example.subscriptioncalendar.ui.components.SheetBar
import org.example.subscriptioncalendar.ui.components.SubscriptionRowLabel
import org.example.subscriptioncalendar.ui.components.calendarSurface
import org.example.subscriptioncalendar.ui.components.symbol
import org.example.subscriptioncalendar.ui.theme.AutoShrinkText
import org.example.subscriptioncalendar.ui.theme.LocalCalendarColors
import org.example.subscriptioncalendar.ui.theme.TactileButton
import org.example.subscriptioncalendar.ui.theme.Type
import org.example.subscriptioncalendar.ui.theme.rememberIsAccessibilityText
import kotlin.math.max

/**
 * Port of `MonthDetail` in MonthDetail.swift: the full month by category and
 * date, presented as the summary sheet. The toolbar's "Privacy policy" link
 * pushes [LocalPrivacy] inside the sheet, the port of the NavigationLink in
 * the Swift view.
 */
@Composable
fun MonthDetail(
    page: RenewalMonth,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalCalendarColors.current
    var showPrivacy by remember { mutableStateOf(false) }
    BackHandler(enabled = showPrivacy) { showPrivacy = false }

    Column(modifier.fillMaxSize().background(colors.canvas)) {
        if (showPrivacy) {
            SheetBar(
                title = "Demo privacy",
                leading = { PrivacyBackButton { showPrivacy = false } },
            )
        } else {
            SheetBar(
                title = "Month summary",
                leading = {
                    TactileButton(
                        onClick = { showPrivacy = true },
                        modifier = Modifier.testTag("subscriptions.privacy"),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FrontHand,
                                contentDescription = null,
                                tint = colors.ink,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(text = "Privacy policy", style = Type.regular(17), color = colors.ink)
                        }
                    }
                },
                trailing = {
                    TactileButton(onClick = onDone) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Done",
                            tint = colors.ink,
                            modifier = Modifier.size(44.dp).padding(12.dp),
                        )
                    }
                },
            )
        }

        AnimatedContent(
            targetState = showPrivacy,
            transitionSpec = {
                // iOS NavigationStack push: the incoming page slides in from
                // the trailing edge while the old one slides a third out.
                (slideInHorizontally(tween(350, easing = FastOutSlowInEasing)) { it } +
                    fadeIn(tween(350, easing = FastOutSlowInEasing))) togetherWith
                    (slideOutHorizontally(tween(350, easing = FastOutSlowInEasing)) { -it / 3 } +
                        fadeOut(tween(350, easing = FastOutSlowInEasing)))
            },
            label = "summary-push",
        ) { privacy ->
            if (privacy) {
                LocalPrivacy()
            } else {
                MonthSummaryContent(page)
            }
        }
    }
}

@Composable
private fun PrivacyBackButton(onBack: () -> Unit) {
    val colors = LocalCalendarColors.current
    TactileButton(onClick = onBack) {
        Icon(
            imageVector = Icons.Filled.ChevronLeft,
            contentDescription = "Back",
            tint = colors.ink,
            modifier = Modifier.size(44.dp).padding(12.dp),
        )
    }
}

/** The summary scroll body (Swift `MonthDetail.body`). */
@Composable
private fun MonthSummaryContent(page: RenewalMonth) {
    val colors = LocalCalendarColors.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 550.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // The header card: full month total, count and, in the
                // current month, the earlier/remaining split.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .calendarSurface()
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Scheduled in ${page.period}",
                        style = Type.medium(15),
                        color = colors.ink,
                    )
                    val fullAmount = Renewal.money(page.fullAmount)
                    Box(
                        // Swift .accessibilityLabel("Full month total") +
                        // .accessibilityValue(money); testTag outer so
                        // clearAndSetSemantics keeps it.
                        Modifier
                            .clearAndSetSemantics {
                                contentDescription = "Full month total, $fullAmount"
                            }
                            .testTag("summary.full"),
                    ) {
                        AutoShrinkText(
                            text = fullAmount,
                            style = Type.semibold(34).copy(color = colors.ink),
                            minScale = 0.45f,
                        )
                    }
                    Text(
                        text = if (page.events.size == 1) "1 renewal" else "${page.events.size} renewals",
                        style = Type.regular(15),
                        color = colors.ink,
                    )
                    if (page.current) {
                        HorizontalDivider(
                            color = colors.separator,
                            thickness = 0.5.dp,
                            modifier = Modifier.padding(vertical = 7.dp),
                        )
                        LabeledRow(
                            label = "Earlier dates",
                            value = Renewal.money(page.fullAmount - page.cents),
                            labelStyle = Type.regular(17),
                            valueStyle = Type.regular(17),
                        )
                        val remaining = Renewal.money(page.cents)
                        LabeledRow(
                            label = "Remaining",
                            value = remaining,
                            labelStyle = Type.semibold(17),
                            valueStyle = Type.semibold(17),
                            modifier = Modifier
                                .clearAndSetSemantics {
                                    contentDescription = "Remaining, $remaining"
                                }
                                .testTag("summary.remaining"),
                        )
                    }
                }

                if (page.events.isNotEmpty()) {
                    CategoryBreakdown(page)

                    Text(
                        text = "All scheduled renewals",
                        style = Type.semibold(17),
                        color = colors.ink,
                        modifier = Modifier.semantics { heading() },
                    )

                    // Swift LazyVStack with hairline separators inset by the
                    // 43pt row icon column.
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .calendarSurface()
                            .padding(horizontal = 16.dp),
                    ) {
                        val review = remember { SubscriptionReview() }
                        val detailFormat = page.config.formatters.weekdayAbbrevMonthAbbrevDay
                        page.events.forEachIndexed { index, event ->
                            if (index != 0) {
                                HorizontalDivider(
                                    color = colors.separator,
                                    thickness = 0.5.dp,
                                    modifier = Modifier.padding(start = 43.dp),
                                )
                            }
                            val detail = event.date.format(detailFormat)
                            val money = Renewal.money(event.renewal.cents)
                            SubscriptionRowLabel(
                                plan = event.renewal,
                                detail = detail,
                                review = review,
                                modifier = Modifier
                                    .heightIn(min = 54.dp)
                                    // Swift .accessibilityElement(children: .combine).
                                    .clearAndSetSemantics {
                                        contentDescription =
                                            "${event.renewal.name}, $detail, $money"
                                    },
                            )
                        }
                    }
                }

                Text(
                    text = "These amounts follow the dates you entered. This app doesn't check whether a payment went through.",
                    style = Type.regular(15),
                    color = colors.menuText,
                )
            }
        }
    }
}

/** Swift `LabeledContent`: a leading label with a trailing value. */
@Composable
private fun LabeledRow(
    label: String,
    value: String,
    labelStyle: TextStyle,
    valueStyle: TextStyle,
    modifier: Modifier = Modifier,
) {
    val colors = LocalCalendarColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = labelStyle, color = colors.ink)
        Text(
            text = value,
            style = valueStyle,
            color = colors.ink,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.End,
        )
    }
}

/**
 * Port of `CategoryBreakdown` in MonthDetail.swift: every category's share of
 * the month with a capsule progress bar sized by its cents.
 */
@Composable
private fun CategoryBreakdown(page: RenewalMonth) {
    val colors = LocalCalendarColors.current
    val accessibilityText = rememberIsAccessibilityText()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .calendarSurface()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Text(
            text = "Full month by category",
            style = Type.semibold(17),
            color = colors.ink,
            modifier = Modifier.semantics { heading() },
        )
        val total = max(1L, page.fullAmount)
        page.groups.forEach { group ->
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                // Swift .accessibilityElement(children: .combine).
                modifier = Modifier.clearAndSetSemantics {
                    contentDescription = "${group.kind.displayName}, ${Renewal.money(group.cents)}"
                },
            ) {
                if (accessibilityText) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CategoryLabel(group)
                        CategoryAmount(group)
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.weight(1f)) { CategoryLabel(group) }
                        CategoryAmount(group)
                    }
                }
                CategoryBar(group, total)
            }
        }
    }
}

@Composable
private fun CategoryLabel(group: RenewalMonth.Group) {
    val colors = LocalCalendarColors.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = group.kind.symbol,
            contentDescription = null,
            tint = colors.ink,
            modifier = Modifier.size(17.dp),
        )
        Text(
            text = group.kind.displayName,
            style = Type.medium(17),
            color = colors.ink,
        )
    }
}

@Composable
private fun CategoryAmount(group: RenewalMonth.Group) {
    val colors = LocalCalendarColors.current
    Text(
        text = Renewal.money(group.cents),
        // Swift `.monospacedDigit()`.
        style = Type.semibold(17).copy(fontFeatureSettings = "tnum"),
        color = colors.ink,
    )
}

/** The capsule track with the ink fill, at least 6dp wide (Swift `GeometryReader`). */
@Composable
private fun CategoryBar(group: RenewalMonth.Group, total: Long) {
    val colors = LocalCalendarColors.current
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(7.dp),
    ) {
        val availableWidth = maxWidth
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(colors.menu),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width((availableWidth * (group.cents.toFloat() / total.toFloat())).coerceAtLeast(6.dp))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(colors.ink),
            )
        }
    }
}

/**
 * Port of `LocalPrivacy` in SubscriptionCalendar.swift: the demo describes its
 * own data handling. Two rows on a grouped paper list.
 */
@Composable
private fun LocalPrivacy() {
    val colors = LocalCalendarColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .calendarSurface(),
        ) {
            Text(
                text = "Changes stay in memory until you close the demo. Relaunching restores the sample calendar.",
                style = Type.regular(17),
                color = colors.ink,
                modifier = Modifier.padding(16.dp),
            )
            HorizontalDivider(
                color = colors.separator,
                thickness = 0.5.dp,
                modifier = Modifier.padding(start = 16.dp),
            )
            Text(
                text = "The demo does not connect to a bank, process payments or cancel services.",
                style = Type.regular(17),
                color = colors.ink,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}
