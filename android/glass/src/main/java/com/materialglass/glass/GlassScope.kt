package com.materialglass.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Receiver scope of [GlassScope]. Glass declared with [glass] doesn't draw
 * where it sits in the tree: like a shared element in a SharedTransitionScope,
 * it's lifted into an overlay that the [GlassScope] draws above the rest of
 * its content. Everything else in the scope is what the glass refracts, so a
 * glass element can live anywhere in the scope, including inside the content
 * it sits on (e.g. a glass slider thumb refracting both its own rail and the
 * screen behind it).
 */
@Stable
internal sealed interface GlassScope {
    /**
     * Renders this node as a glass rounded rect, with the node's content (and
     * everything after this modifier in the chain) on top of the glass.
     * Modifiers before this one still draw in place, so put clips and
     * graphicsLayers that should affect the content after it.
     *
     * Trade-offs of the overlay: the glass and its content draw above all
     * non-glass content in the scope, and ancestor clips, alpha and transforms
     * between the scope and this node don't apply to them.
     *
     * @param cornerRadius radius applied to every corner unless an individual
     * corner radius is supplied; values past half the shortest side clamp to a stadium.
     * @param tint color mixed into the refracted backdrop; alpha is strength.
     * @param group glass sharing a group renders as one surface and blobs
     * together within [groupMergeRadius]. Without a group the glass draws on
     * its own and never merges.
     * @param scale scales the glass shape about its center, independent of
     * layout, e.g. to shrink the glass away while the node keeps its size.
     * @param appearance overrides the [GlassScope]'s appearance for this
     * glass, e.g. a component's own tuned look. A group renders with its first
     * member's appearance, so give every member the same one.
     * @param mergeRadius how far this glass reaches to blob with the rest of
     * its [group]. Two neighbors blob within the larger of their radii. Animate it to make one
     * member reach for its neighbors, e.g. while pressed.
     * @param groupMergeRadius minimum merge radius for the whole group.
     */
    fun Modifier.glass(
        cornerRadius: Dp = 0.dp,
        topStart: Dp = cornerRadius,
        topEnd: Dp = cornerRadius,
        bottomEnd: Dp = cornerRadius,
        bottomStart: Dp = cornerRadius,
        tint: Color = Color.Transparent,
        group: GlassGroup? = null,
        groupMergeRadius: Dp = 0.dp,
        scale: Float = 1f,
        appearance: GlassConfig? = null,
        mergeRadius: Dp = 0.dp,
    ): Modifier
}

internal data class GlassGroup(val id: String)

internal object GlassScopeTraversalKey

/**
 * Hosts glass: draws [content] as the backdrop, then every glass element
 * declared inside it (via [GlassScope.glass]) on top, refracting that backdrop.
 *
 * @param appearance the look of any glass that doesn't set its own.
 */
@Composable
internal fun GlassScope(
    modifier: Modifier = Modifier,
    appearance: GlassConfig = GlassConfig(),
    content: @Composable GlassScope.() -> Unit,
) {
    val scope = remember { GlassScopeImpl() }
    Box(modifier = modifier.then(GlassScopeElement(scope, appearance))) {
        scope.content()
    }
}

/**
 * The registry tying glass elements to the [GlassScopeNode] that draws them.
 * Elements register in attach order, which is also the order they draw in.
 */
internal class GlassScopeImpl : GlassScope {
    internal val elements = mutableListOf<GlassElementNode>()
    internal var root: GlassScopeNode? = null

    internal fun register(element: GlassElementNode) {
        if (element !in elements) elements += element
        invalidate()
    }

    internal fun unregister(element: GlassElementNode) {
        if (elements.remove(element)) invalidate()
    }

    /** Redraws the overlay, e.g. after an element moved or changed. */
    internal fun invalidate() {
        root?.takeIf { it.isAttached }?.invalidateDraw()
    }

    override fun Modifier.glass(
        cornerRadius: Dp,
        topStart: Dp,
        topEnd: Dp,
        bottomEnd: Dp,
        bottomStart: Dp,
        tint: Color,
        group: GlassGroup?,
        groupMergeRadius: Dp,
        scale: Float,
        appearance: GlassConfig?,
        mergeRadius: Dp,
    ): Modifier = this then GlassElement(
        this@GlassScopeImpl,
        GlassCorners(topStart, topEnd, bottomEnd, bottomStart),
        tint,
        group,
        groupMergeRadius,
        scale,
        appearance,
        mergeRadius,
    )
}
