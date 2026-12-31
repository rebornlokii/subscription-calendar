package com.materialglass.glass

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun GlassEffect(
    modifier: Modifier = Modifier,
    config: GlassConfig = GlassConfig(),
    content: @Composable () -> Unit,
) {
    GlassScope(modifier, config) { content() }
}

fun Modifier.glass(
    config: GlassConfig = GlassConfig(),
    cornerRadius: Dp = 0.dp,
    topStart: Dp = cornerRadius,
    topEnd: Dp = cornerRadius,
    bottomEnd: Dp = cornerRadius,
    bottomStart: Dp = cornerRadius,
    tint: Color = Color.Transparent,
    group: String? = null,
    groupMergeRadius: Dp = 0.dp,
    scale: Float = 1f,
    mergeRadius: Dp = 0.dp,
): Modifier = this then GlassElement(
    scope = null,
    corners = GlassCorners(topStart, topEnd, bottomEnd, bottomStart),
    tint = tint,
    group = group?.let(::GlassGroup),
    groupMergeRadius = groupMergeRadius,
    scale = scale,
    appearance = config,
    mergeRadius = mergeRadius,
)
