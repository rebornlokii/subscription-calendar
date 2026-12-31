package org.example.subscriptioncalendar.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.example.subscriptioncalendar.core.SubscriptionCategory
import org.example.subscriptioncalendar.core.SubscriptionMerchant
import org.example.subscriptioncalendar.ui.theme.IconPalette
import org.example.subscriptioncalendar.ui.theme.LocalCalendarColors

/**
 * Small, fully offline category sticker. A merchant name never leaves the
 * device to fetch an icon.
 */
@Composable
fun SubscriptionIcon(
    name: String,
    size: Dp,
    category: SubscriptionCategory = SubscriptionCategory.UNKNOWN,
    modifier: Modifier = Modifier,
) {
    val colors = LocalCalendarColors.current
    // The cleaned merchant name drives the palette index and the fallback mark.
    val key = remember(name) { SubscriptionMerchant(name).name }
    val background by animateColorAsState(
        targetValue = iconBackground(key, colors.control),
        animationSpec = tween(durationMillis = 180, easing = EaseInOut),
        label = "subscription-icon-background",
    )
    val shape = RoundedCornerShape(size * 0.30f)
    Box(
        modifier
            .size(size)
            .background(background, shape)
            .border(0.5.dp, Color.Black.copy(alpha = 0.09f), shape)
            .clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        val symbol = category.symbol
        Crossfade(
            targetState = symbol,
            animationSpec = tween(durationMillis = 180, easing = EaseInOut),
            label = "subscription-icon-content",
        ) { image ->
            if (image != null) {
                Icon(
                    imageVector = image,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.46f),
                )
            } else {
                // Scale the 18sp initial proportionally to the sticker size;
                // the reference sticker in the design is 32dp.
                val fontSize = with(LocalDensity.current) { (18.dp * (size / 32.dp)).toSp() }
                Text(
                    text = key.take(1).uppercase().ifEmpty { "+" },
                    style = TextStyle(fontWeight = FontWeight.Bold, fontSize = fontSize),
                    color = Color.White,
                )
            }
        }
    }
}

/**
 * The sticker tilt in degrees. A given service keeps the same angle when it
 * moves to another weekday. Returns -7 when the first UTF-8 byte of the
 * cleaned name is even, and 7 otherwise (empty names tilt 7).
 */
fun subscriptionTilt(name: String): Float {
    val key = SubscriptionMerchant(name).name
    val first = key.toByteArray(Charsets.UTF_8).firstOrNull() ?: return 7f
    return if ((first.toInt() and 0xff) % 2 == 0) -7f else 7f
}

/**
 * The sticker color: the control color when the cleaned key is empty,
 * otherwise the palette color at the folded UTF-8 byte hash index.
 */
private fun iconBackground(key: String, control: Color): Color {
    if (key.isEmpty()) return control
    val index = key.toByteArray(Charsets.UTF_8)
        .fold(0) { acc, byte -> (acc * 31 + (byte.toInt() and 0xff)) % IconPalette.size }
    return IconPalette[index]
}
