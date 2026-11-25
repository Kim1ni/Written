package com.kmp.written.ui.components.modifiers

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun Modifier.fadingEdges(
    scrollableState: ScrollableState,
    orientation: Orientation,
    length: Dp = 48.dp
): Modifier {
    val canScrollStart by remember { derivedStateOf { scrollableState.canScrollBackward } }
    val canScrollEnd by remember { derivedStateOf { scrollableState.canScrollForward } }

    val startFade by animateFloatAsState(if (canScrollStart) 1f else 0f)
    val endFade by animateFloatAsState(if (canScrollEnd) 1f else 0f)

    return this
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
            drawContent()
            val isVertical = orientation == Orientation.Vertical
            val extentOfOrientation = if (isVertical) size.height else size.width

            val stop = length.toPx().coerceAtMost(extentOfOrientation / 2) / extentOfOrientation
            val stops = arrayOf(
                0f to Color.Black.copy(alpha = 1f - startFade),
                stop to Color.Black,
                1f - stop to Color.Black,
                1f to Color.Black.copy(alpha = 1f - endFade)
            )
            drawRect(
                brush = if (isVertical) {
                    Brush.verticalGradient(*stops)
                } else {
                    Brush.horizontalGradient(*stops)
                },
                blendMode = BlendMode.DstIn
            )
        }
}
