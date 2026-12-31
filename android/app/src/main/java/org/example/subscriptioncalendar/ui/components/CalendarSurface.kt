package org.example.subscriptioncalendar.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.example.subscriptioncalendar.ui.theme.AutoShrinkText
import org.example.subscriptioncalendar.ui.theme.LocalCalendarColors
import org.example.subscriptioncalendar.ui.theme.TactileButton
import org.example.subscriptioncalendar.ui.theme.Type

/**
 * Port of `calendarSurface()` in Sheet.swift: the printed page — a paper
 * fill with a hairline edge, keeping the page visible over the canvas in
 * dark appearance.
 */
fun Modifier.calendarSurface(cornerRadius: Dp = 16.dp): Modifier = composed {
    val colors = LocalCalendarColors.current
    val shape = RoundedCornerShape(cornerRadius)
    background(colors.paper, shape).border(0.75.dp, colors.edge, shape)
}

/** Port of `calendarPage()` in Sheet.swift: the canvas behind the printed page. */
fun Modifier.calendarPage(): Modifier = composed {
    val colors = LocalCalendarColors.current
    background(colors.canvas)
}

/**
 * The inline navigation bar of an iOS sheet, recreated for the Android port:
 * a 48dp canvas bar with a centered, shrinking title and leading/trailing
 * bar buttons, over a hairline separator.
 *
 * Bar buttons placed in [leading] and [trailing] should be about 44 x 44dp
 * touch targets showing either an icon of roughly 20dp, or a text label of
 * about 17sp (regular weight for Cancel, semibold for Save/Done).
 */
@Composable
fun SheetBar(
    title: String,
    modifier: Modifier = Modifier,
    leading: @Composable RowScope.() -> Unit = {},
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val colors = LocalCalendarColors.current
    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(colors.canvas),
        ) {
            AutoShrinkText(
                text = title,
                style = Type.semibold(17).copy(color = colors.ink, textAlign = TextAlign.Center),
                minScale = 0.7f,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 56.dp),
            )
            Row(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                leading()
            }
            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                trailing()
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(colors.separator),
        )
    }
}

/**
 * Port of `CloseButton` in Sheet.swift: a 44 x 44dp tactile button with an
 * "xmark" glyph, tinted with the ink color.
 */
@Composable
fun CloseButton(onClose: () -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalCalendarColors.current
    TactileButton(
        onClick = onClose,
        modifier = modifier.size(44.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clearAndSetSemantics {
                    contentDescription = "Close"
                    role = Role.Button
                    onClick(label = "Close") { onClose(); true }
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = null,
                tint = colors.ink,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
