package org.example.subscriptioncalendar.ui.calendar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Port of `SubscriptionPageCurl`: peel the printed face around a moving,
 * slightly diagonal cylinder. The paper's reverse travels over the binding
 * while the next month's page stays stationary.
 *
 * The iOS view snapshots the page with `ImageRenderer` and replays the
 * `CGImage` through a SwiftUI `GraphicsContext`; this port replays the two
 * recorded `GraphicsLayer`s ([face] and [rings]) through a Compose `Canvas`.
 *
 * Sizes that were points on iOS (the 44 pt curl radius, the 166 pt reverse,
 * the 22 pt corner, the 8 pt ring gap) are converted from dp so the peel
 * keeps its proportions at every screen density; everything else is 1:1 with
 * the Swift draw math. The paper travels above the rings and casts a shadow
 * outside the card.
 *
 * @param progress the curl progress, 0 (page flat) to 1 (page fully peeled).
 * Passed as a supplier so the value is read during the draw phase instead of
 * recomposing on every animation frame.
 * @param faceReady once the hidden recorders have captured the page, the
 * strips take over; until then the snapshot is replayed flat so the handoff
 * from the live page is seamless.
 */
@Composable
internal fun SubscriptionPageCurl(
    pageWidth: Dp,
    pageHeight: Dp,
    paper: Color,
    face: GraphicsLayer,
    rings: GraphicsLayer,
    faceReady: Boolean,
    progress: () -> Float,
    modifier: Modifier = Modifier,
) {
    // Allow the page to travel above the rings and cast a shadow outside the card.
    val top = pageHeight * 0.67f
    Box(
        modifier
            .overlayPassThrough(matchParentWidth = false)
            .offset(x = (-32).dp, y = -top)
            .requiredSize(pageWidth + 64.dp, pageHeight + top + 32.dp)
            .clearAndSetSemantics {},
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val side = 32.dp.toPx()
            val topPx = top.toPx()
            if (!faceReady) {
                translate(Offset(side, topPx)) { drawLayer(face) }
                return@Canvas
            }
            translate(Offset(side, topPx)) {
                drawCurl(
                    progressValue = progress(),
                    pageW = pageWidth.toPx(),
                    pageH = pageHeight.toPx(),
                    paper = paper,
                    face = face,
                    rings = rings,
                )
            }
        }
    }
}

/** Shared fold-space values for one frame of the peel. */
private class Curl(
    val pageW: Float,
    val pageH: Float,
    val width: Float,
    val tilt: Float,
    val fold: Float,
    val face: GraphicsLayer,
)

/** Port of `drawPage(in:size:rings:)`, 1:1. */
private fun DrawScope.drawCurl(
    progressValue: Float,
    pageW: Float,
    pageH: Float,
    paper: Color,
    face: GraphicsLayer,
    rings: GraphicsLayer,
) {
    val p = progressValue.coerceIn(0f, 1f)
    val lift = min(1f, p / 0.8f)
    val fold = pageH * pow(1f - lift, 1.5f)
    val tilt = -7f * min(1f, p * 8f) * pow(1f - p, 0.9f)
    val radius = min(44.dp.toPx(), fold * 0.7f) * min(1f, p * 7f)
    val reverse = max(0f, (p - 0.18f) / 0.82f)
    val height = min(166.dp.toPx(), pageH * 0.54f) *
        pow(max(0.0, sin(PI * pow(reverse.toDouble(), 1.2))).toFloat(), 1.35f)
    val width = pageW * (1f + 0.055f * sin(PI * p).toFloat())
    val curl = Curl(pageW, pageH, width, tilt, fold, face)
    val ringGap = 8.dp.toPx()

    translate(Offset(pageW / 2f, fold)) {
        rotate(degrees = tilt, pivot = Offset.Zero) {
            drawFoldShadow(p, width)
            // Work in fold coordinates. Each strip maps an equal arc of paper
            // to its projected height. Only the curling edge needs subdivision.
            if (fold > 0f) {
                strip(-pageH * 1.2f, -radius, -pageH * 1.2f, 1f, curl)
                if (radius > 0f) {
                    val step = (PI / 24.0).toFloat()
                    for (index in 0 until 12) {
                        val angle = index * step
                        val y = radius * (sin(angle) - 1f)
                        val end = radius * (sin(angle + step) - 1f)
                        strip(y, end, radius * (angle - 1f), (end - y) / (radius * step), curl)
                    }
                }
            }
            // The binding is covered only while the reverse of the sheet
            // passes over it.
            if (fold > ringGap) drawRings(rings, curl, ringGap)
            if (height > 0f) drawBackFace(height, width, reverse, paper)
            if (fold <= ringGap) drawRings(rings, curl, ringGap)
        }
    }
}

/**
 * Approximation of the Swift layer filter `.shadow(color: .black.opacity(0.23
 * * sin(.pi * progress)), radius: 9, y: 8)`: a soft vertical-gradient band
 * centered on the fold edge, fading to transparent at both ends. Compose
 * cannot tint a `GraphicsLayer` replay per strip, so the combined shadow of
 * the peeling edge is drawn once behind it.
 */
private fun DrawScope.drawFoldShadow(p: Float, width: Float) {
    val shadow = 0.23f * sin(PI * p).toFloat()
    if (shadow <= 0.003f) return
    val band = 12.dp.toPx()
    drawRect(
        brush = Brush.verticalGradient(
            colorStops = listOf(
                0f to Color.Transparent,
                0.5f to Color.Black.copy(alpha = shadow),
                1f to Color.Transparent,
            ),
            startY = -band,
            endY = band,
        ),
        topLeft = Offset(-width / 2f, -band),
        size = Size(width, band * 2f),
    )
}

/**
 * Port of the nested `strip(from:to:source:scale:)`: clip the strip's slice of
 * fold space, then map the source arc of the page image into it. Swift clips
 * without antialiasing; `clipRect` clips with it, which is imperceptible for
 * axis-aligned slices.
 */
private fun DrawScope.strip(
    y: Float,
    end: Float,
    source: Float,
    scale: Float,
    curl: Curl,
) {
    clipRect(left = -curl.width, top = y, right = curl.width, bottom = end + 0.35f) {
        withTransform({
            translate(left = 0f, top = y - source * scale)
            scale(scaleX = 1f, scaleY = scale, pivot = Offset.Zero)
            rotate(degrees = -curl.tilt, pivot = Offset.Zero)
        }) {
            translate(Offset(-curl.pageW / 2f, -curl.fold)) {
                drawLayer(curl.face)
            }
        }
    }
}

/** Port of the nested `drawRings()`: the binding, drawn to cancel the tilt. */
private fun DrawScope.drawRings(rings: GraphicsLayer, curl: Curl, ringGap: Float) {
    rotate(degrees = -curl.tilt, pivot = Offset.Zero) {
        translate(Offset(-curl.pageW / 2f, -curl.fold - ringGap)) {
            drawLayer(rings)
        }
    }
}

/** The reverse of the sheet: paper fill plus its lighting gradient. */
private fun DrawScope.drawBackFace(height: Float, width: Float, reverse: Float, paper: Color) {
    val rect = Rect(-width / 2f, -height, width / 2f, height + 0.5f)
    val corner = min(22.dp.toPx(), height / 2f)
    val back = Path().apply { addRoundRect(rect, CornerRadius(22.dp.toPx(), corner)) }
    drawPath(back, color = paper)
    drawPath(
        back,
        brush = Brush.verticalGradient(
            colorStops = listOf(
                0f to Color.Black.copy(alpha = 0.13f * reverse),
                0.32f to Color.White.copy(alpha = 0.055f),
                0.68f to Color.Black.copy(alpha = 0.04f),
                1f to Color.Black.copy(alpha = 0.22f),
            ),
            startY = -height,
            endY = 0f,
        ),
    )
}
