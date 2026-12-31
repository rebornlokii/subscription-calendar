package org.example.subscriptioncalendar.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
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
 * Design sizes are authored for the default (Large) content size and scale
 * with the user's font setting through `sp` — the equivalent of the Swift
 * `ScaledSystemFont` modifier in Typography.swift. Swift uses the system
 * *rounded* design; Android ships no rounded system typeface, so the default
 * sans-serif family is used with the same sizes, weights and tracking
 * (1 Swift point == 1 dp == 1 sp at the default size).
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
 * Swift's `typeSize.isAccessibilityCategory` kicks in above `.xxxLarge`
 * (roughly 1.5x the default body). Used to switch row layouts to a stack.
 */
@Composable
fun rememberIsAccessibilityText(): Boolean = LocalDensity.current.fontScale >= 1.5f

/** The app caps the printed page at `.xLarge` (roughly 1.35x font scale). */
val CappedFontScale: Float = 1.35f

/** Ports with a minScaleFactor: shrink text toward `minScale` to fit one line. */
@Composable
fun AutoShrinkText(
    text: String,
    style: TextStyle,
    minScale: Float,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
) {
    BoxWithConstraints(modifier.then(Modifier.widthIn(max = maxWidth))) {
        val textMeasurer = rememberTextMeasurer()
        val density = LocalDensity.current
        val scale = remember(text, style, maxWidth, density) {
            val widthPx = with(density) { maxWidth.toPx() }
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
 * Port of `TactilePressButtonStyle` in Typography.swift: subtle tactile press
 * feedback for custom-styled buttons and interactive cards. Honors Reduce
 * Motion by falling back to an opacity-only press state.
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

/** Kotlin clamp helper matching Swift's `min/max` free functions on mixed types. */
fun fraction(value: Float, min: Float, max: Float): Float = min(max, max(min, value))
