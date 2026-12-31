package org.example.subscriptioncalendar.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import org.example.subscriptioncalendar.ui.theme.CapsuleShape

/** The `Color(white:)` grays from the Swift source. */
private fun gray(value: Float): Color = Color(value, value, value)

/**
 * Port of `CalendarBinding` in SubscriptionCalendarView.swift: the twelve
 * binding rings across the top of the calendar. Decorative only — it never
 * takes touches and is hidden from accessibility.
 */
@Composable
fun CalendarBinding(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clearAndSetSemantics { }
            .padding(horizontal = 24.dp),
    ) {
        repeat(12) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(19.5.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                // The ring, drawn below the capsule.
                Box(
                    modifier = Modifier
                        .offset(y = 2.dp)
                        .size(10.dp)
                        .background(
                            Brush.verticalGradient(listOf(gray(0.26f), gray(0.54f))),
                            CircleShape,
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.38f), CircleShape),
                )
                // The capsule, on top.
                Box(
                    modifier = Modifier
                        .size(width = 6.8.dp, height = 19.5.dp)
                        .graphicsLayer {
                            shape = CapsuleShape
                            shadowElevation = 1.dp.toPx()
                        }
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    gray(0.55f),
                                    gray(0.82f),
                                    Color.White,
                                    gray(0.88f),
                                    gray(0.67f),
                                    gray(0.49f),
                                ),
                            ),
                            CapsuleShape,
                        )
                        .border(0.5.dp, Color.Black.copy(alpha = 0.12f), CapsuleShape),
                )
            }
        }
    }
}
