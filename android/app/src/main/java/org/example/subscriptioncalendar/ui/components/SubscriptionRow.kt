package org.example.subscriptioncalendar.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import kotlin.math.max
import org.example.subscriptioncalendar.core.Renewal
import org.example.subscriptioncalendar.core.SubscriptionReview
import org.example.subscriptioncalendar.ui.theme.LocalCalendarColors
import org.example.subscriptioncalendar.ui.theme.TactileButton
import org.example.subscriptioncalendar.ui.theme.Type
import org.example.subscriptioncalendar.ui.theme.rememberIsAccessibilityText

/**
 * Port of `SubscriptionRow` in RenewalList.swift: one row of the upcoming
 * list. The row is a tactile button whose merged accessibility element reads
 * the name, detail line and price, with the edit hint attached to the
 * activation action.
 */
@Composable
fun SubscriptionRow(
    plan: Renewal,
    detail: String,
    review: SubscriptionReview,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val price = Renewal.money(plan.cents)
    TactileButton(
        onClick = onClick,
        pressedScale = 0.985f,
        modifier = modifier.testTag("subscriptions.renewal"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 47.dp),
            contentAlignment = Alignment.Center,
        ) {
            SubscriptionRowLabel(
                plan = plan,
                detail = detail,
                review = review,
                // Swift: .accessibilityElement(children: .combine) on the button.
                // The merged row element reads name, detail and price together,
                // and the hint rides on the activation action's label.
                modifier = Modifier.clearAndSetSemantics {
                    contentDescription = listOf(plan.name, detail, price).joinToString(", ")
                    role = Role.Button
                    onClick(label = "Edit subscription") { onClick(); true }
                },
            )
        }
    }
}

/**
 * Port of `SubscriptionRowLabel` in RenewalList.swift. Stacks the price
 * under the name/detail column at accessibility text sizes (Swift's
 * `AnyLayout` switch).
 */
@Composable
fun SubscriptionRowLabel(
    plan: Renewal,
    detail: String,
    review: SubscriptionReview,
    modifier: Modifier = Modifier,
) {
    val colors = LocalCalendarColors.current
    val stacked = rememberIsAccessibilityText()
    val price = Renewal.money(plan.cents)
    Row(
        modifier = modifier.padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SubscriptionIcon(name = plan.name, size = 32.dp, category = review.icon(plan))
        if (stacked) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(text = plan.name, style = Type.semibold(15, -0.15f), color = colors.ink)
                    Text(text = detail, style = Type.regular(12, -0.05f), color = colors.detail)
                }
                MinScaleText(
                    text = price,
                    style = Type.semibold(15, -0.35f).copy(color = colors.ink),
                    minScale = 0.6f,
                    modifier = Modifier.offset(y = (-1).dp),
                )
            }
        } else {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(text = plan.name, style = Type.semibold(15, -0.15f), color = colors.ink)
                Text(text = detail, style = Type.regular(12, -0.05f), color = colors.detail)
            }
            MinScaleText(
                text = price,
                style = Type.semibold(15, -0.35f).copy(color = colors.ink),
                minScale = 0.6f,
                modifier = Modifier.offset(y = (-1).dp),
            )
        }
    }
}

/**
 * SwiftUI's `minimumScaleFactor`: shrink the text toward [minScale] when its
 * single line is wider than the available width. Unlike the shared
 * [org.example.subscriptioncalendar.ui.theme.AutoShrinkText], this sizes
 * itself to the text instead of filling the available width, so it can sit
 * as a trailing element inside a Row.
 */
@Composable
internal fun MinScaleText(
    text: String,
    style: TextStyle,
    minScale: Float,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier) {
        val maxWidthPx = constraints.maxWidth
        val fittedStyle = if (maxWidthPx == Constraints.Infinity) {
            style
        } else {
            val textMeasurer = rememberTextMeasurer()
            remember(text, style, maxWidthPx) {
                val measured = textMeasurer.measure(AnnotatedString(text), style)
                val scale = if (measured.size.width <= maxWidthPx) {
                    1f
                } else {
                    max(minScale, maxWidthPx.toFloat() / measured.size.width)
                }
                if (scale == 1f) {
                    style
                } else {
                    style.copy(
                        fontSize = if (style.fontSize.isSpecified) style.fontSize * scale else style.fontSize,
                        letterSpacing = if (style.letterSpacing.isSpecified) style.letterSpacing * scale else style.letterSpacing,
                    )
                }
            }
        }
        Text(
            text = text,
            style = fittedStyle,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
        )
    }
}
