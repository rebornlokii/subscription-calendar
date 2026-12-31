package com.materialglass.glass

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.TraversableNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.traverseAncestors
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.unit.Dp

internal data class GlassElement(
    val scope: GlassScopeImpl?,
    val corners: GlassCorners,
    val tint: Color,
    val group: GlassGroup?,
    val groupMergeRadius: Dp,
    val scale: Float,
    val appearance: GlassConfig?,
    val mergeRadius: Dp,
) : ModifierNodeElement<GlassElementNode>() {
    override fun create() =
        GlassElementNode(scope, corners, tint, group, groupMergeRadius, scale, appearance, mergeRadius)

    override fun update(node: GlassElementNode) =
        node.update(scope, corners, tint, group, groupMergeRadius, scale, appearance, mergeRadius)
}

/**
 * One glass element. Draws nothing in place: it records its content into
 * [contentLayer] and tracks its [coordinates], and the scope's
 * [GlassScopeNode] draws the glass and then that layer in its overlay. Because
 * nothing is drawn in place, the scope's backdrop capture never contains this
 * element, so its glass can't end up refracting itself.
 */
internal class GlassElementNode(
    initialScope: GlassScopeImpl?,
    corners: GlassCorners,
    tint: Color,
    group: GlassGroup?,
    groupMergeRadius: Dp,
    scale: Float,
    appearance: GlassConfig?,
    mergeRadius: Dp,
) : Modifier.Node(),
    DrawModifierNode,
    GlobalPositionAwareModifierNode,
    TraversableNode,
    CompositionLocalConsumerModifierNode {

    private val initialScope = initialScope
    private lateinit var scope: GlassScopeImpl
        private set
    override val traverseKey: Any = GlassScopeTraversalKey
    var corners: GlassCorners = corners
        private set
    var tint: Color = tint
        private set
    var group: GlassGroup? = group
        private set
    var groupMergeRadius: Dp = groupMergeRadius
        private set
    var scale: Float = scale
        private set
    var appearance: GlassConfig? = appearance
        private set
    var mergeRadius: Dp = mergeRadius
        private set

    var coordinates: LayoutCoordinates? = null
        private set
    var contentLayer: GraphicsLayer? = null
        private set

    override fun onAttach() {
        scope = initialScope ?: findScope()
        scope.register(this)
    }

    private fun findScope(): GlassScopeImpl {
        var found: GlassScopeImpl? = null
        traverseAncestors(GlassScopeTraversalKey) { ancestor ->
            found = (ancestor as GlassScopeNode).scope
            false
        }
        return checkNotNull(found) { "Modifier.glass must be used inside GlassEffect." }
    }

    override fun onDetach() {
        scope.unregister(this)
        coordinates = null
        contentLayer?.let { currentValueOf(LocalGraphicsContext).releaseGraphicsLayer(it) }
        contentLayer = null
    }

    fun update(
        scope: GlassScopeImpl?,
        corners: GlassCorners,
        tint: Color,
        group: GlassGroup?,
        groupMergeRadius: Dp,
        scale: Float,
        appearance: GlassConfig?,
        mergeRadius: Dp,
    ) {
        if (scope != null && (!this::scope.isInitialized || scope !== this.scope)) {
            if (this::scope.isInitialized) this.scope.unregister(this)
            this.scope = scope
            scope.register(this)
        }
        this.corners = corners
        this.tint = tint
        this.group = group
        this.groupMergeRadius = groupMergeRadius
        this.scale = scale
        this.appearance = appearance
        this.mergeRadius = mergeRadius
        // Appearance-only changes (e.g. an animated scale) don't move the
        // node, so onGloballyPositioned won't redraw the overlay for them.
        if (this::scope.isInitialized) this.scope.invalidate()
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        this.coordinates = coordinates
        this.scope.invalidate()
    }

    override fun ContentDrawScope.draw() {
        val layer = contentLayer
            ?: currentValueOf(LocalGraphicsContext).createGraphicsLayer().also { contentLayer = it }
        // Recorded, not drawn: the scope draws it above the glass. Later
        // re-records (ripples, etc.) reach the overlay without redrawing it,
        // since the overlay only references this layer.
        layer.record { this@draw.drawContent() }
    }
}
