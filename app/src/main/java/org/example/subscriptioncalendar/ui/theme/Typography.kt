package org.example.subscriptioncalendar.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import kotlin.math.max
import kotlin.math.min

/**
 * Design sizes are authored for the default font scale and scale with the
 * user's font setting through `sp`. The design calls for a rounded typeface;
 * because Android ships no rounded system family, the default sans-serif is
 * used with the same sizes, weights and tracking. At the default font scale,
 * 1 sp corresponds to 1 dp.
 */
object Type {
    fun regular(size: Int, tracking: Float = 0f): TextStyle =
        base(size, FontWeight.Normal, tracking)

    fun medium(size: Int, tracking: Float = 0f): TextStyle =
        base(size, FontWeight.Medium, tracking)

    fun semibold(size: Int, tracking: Float = 0f): TextStyle =
        base(size, FontWeight.SemiBold, tracking)

    private fun base(size: Int, weight: FontWeight, tracking: Float) = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = weight,
        fontSize = size.sp,
        letterSpacing = tracking.sp,
    )
}

/**
 * True when the font scale reaches the accessibility range (roughly 1.5x the
 * default body size). Used to switch row layouts to a stacked arrangement.
 */
@Composable
fun rememberIsAccessibilityText(): Boolean = LocalDensity.current.fontScale >= 1.5f

/** Maximum font scale applied to the printed page (roughly 1.35x). */
val CappedFontScale: Float = 1.35f

/** Shrinks text toward [minScale] as needed so it fits on a single line. */
@Composable
fun AutoShrinkText(
    text: String,
    style: TextStyle,
    minScale: Float,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
) {
    BoxWithConstraints(modifier) {
        val textMeasurer = rememberTextMeasurer()
        val density = LocalDensity.current
        val availableWidth = maxWidth
        val scale = remember(text, style, availableWidth, density) {
            val widthPx = with(density) { availableWidth.toPx() }
            val measured: TextLayoutResult = textMeasurer.measure(AnnotatedString(text), style)
            if (measured.size.width <= widthPx) 1f else max(minScale, widthPx / measured.size.width)
        }
        Box(Modifier.clipToBounds().graphicsLayer {
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(0.5f, 0.5f)
        }) {
            Text(
                text = text,
                style = style,
                maxLines = maxLines,
                overflow = TextOverflow.Clip,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * Subtle tactile press feedback for custom-styled buttons and interactive
 * cards. Honors the reduce-motion setting by falling back to an
 * opacity-only press state.
 */
@Composable
fun TactileButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    pressedScale: Float = 0.97f,
    pressedOpacity: Float = 0.92f,
    enabled: Boolean = true,
    role: Role? = Role.Button,
    content: @Composable () -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) pressedScale else 1f,
        animationSpec = tween(durationMillis = if (pressed) 80 else 160),
        label = "tactile-scale",
    )
    val alpha by animateFloatAsState(
        targetValue = if (pressed) pressedOpacity else 1f,
        animationSpec = tween(durationMillis = if (pressed) 80 else 160),
        label = "tactile-alpha",
    )
    Box(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = role,
                onClick = onClick,
            ),
    ) {
        content()
    }
}

/** Clamps [value] to the `[min, max]` range. */
fun fraction(value: Float, min: Float, max: Float): Float = min(max, max(min, value))
