package com.kmp.written.ui.components.modifiers

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun Modifier.scrollbar(
    scrollableState: ScrollableState,
    orientation: Orientation,
    indicatorThickness: Dp = 6.dp,
    indicatorColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
): Modifier {
    val coroutineScope = rememberCoroutineScope()
    var isDragging by remember { mutableStateOf(false) }
    var isIdleByTimer by remember { mutableStateOf(true) }

    LaunchedEffect(scrollableState.isScrollInProgress) {
        if (scrollableState.isScrollInProgress) {
            isIdleByTimer = false
        } else {
            delay(1200)
            isIdleByTimer = true
        }
    }

    val isVisible = scrollableState.isScrollInProgress || isDragging || !isIdleByTimer
    val animatedAlpha by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 350)
    )

    val (scrollFraction, thumbSizeFraction) = remember(scrollableState) {
        derivedStateOf {
            when (scrollableState) {
                is LazyListState -> {
                    val info = scrollableState.layoutInfo
                    val total = info.totalItemsCount
                    val visible = info.visibleItemsInfo.size
                    if (total > 0 && visible > 0) {
                        val fraction = (scrollableState.firstVisibleItemIndex.toFloat() / (total - visible).coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                        val thumbFrac = (visible.toFloat() / total.toFloat()).coerceIn(0.15f, 1.0f)
                        fraction to thumbFrac
                    } else 0f to 0.2f
                }
                is LazyGridState -> {
                    val info = scrollableState.layoutInfo
                    val total = info.totalItemsCount
                    val visible = info.visibleItemsInfo.size
                    if (total > 0 && visible > 0) {
                        val fraction = (scrollableState.firstVisibleItemIndex.toFloat() / (total - visible).coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                        val thumbFrac = (visible.toFloat() / total.toFloat()).coerceIn(0.15f, 1.0f)
                        fraction to thumbFrac
                    } else 0f to 0.2f
                }
                is ScrollState -> {
                    val max = scrollableState.maxValue.toFloat().coerceAtLeast(1f)
                    val fraction = (scrollableState.value.toFloat() / max).coerceIn(0f, 1f)
                    fraction to 0.25f
                }
                else -> {
                    val canBack = scrollableState.canScrollBackward
                    val canForward = scrollableState.canScrollForward
                    val fraction = when {
                        !canBack -> 0f
                        !canForward -> 1f
                        else -> 0.5f
                    }
                    fraction to 0.2f
                }
            }
        }
    }.value

    return this
        .pointerInput(scrollableState, orientation) {
            detectDragGestures(
                onDragStart = { isDragging = true },
                onDragEnd = { isDragging = false },
                onDragCancel = { isDragging = false },
                onDrag = { change, dragAmount ->
                    change.consume()
                    val deltaPx = if (orientation == Orientation.Vertical) dragAmount.y else dragAmount.x
                    coroutineScope.launch {
                        scrollableState.scroll {
                            scrollBy(deltaPx * 2.5f)
                        }
                    }
                }
            )
        }
        .drawWithContent {
            drawContent()

            if (animatedAlpha > 0.01f) {
                val isVertical = orientation == Orientation.Vertical
                val trackLength = if (isVertical) size.height else size.width
                val thicknessPx = indicatorThickness.toPx()

                val minThumbPx = 36.dp.toPx()
                val thumbLength = (trackLength * thumbSizeFraction).coerceIn(minThumbPx, trackLength)
                val maxOffset = (trackLength - thumbLength).coerceAtLeast(0f)
                val thumbOffset = maxOffset * scrollFraction

                val cornerRadius = CornerRadius(thicknessPx / 2, thicknessPx / 2)

                if (isVertical) {
                    drawRoundRect(
                        color = indicatorColor,
                        topLeft = Offset(size.width - thicknessPx - 2.dp.toPx(), thumbOffset),
                        size = Size(thicknessPx, thumbLength),
                        cornerRadius = cornerRadius,
                        alpha = animatedAlpha
                    )
                } else {
                    drawRoundRect(
                        color = indicatorColor,
                        topLeft = Offset(thumbOffset, size.height - thicknessPx - 2.dp.toPx()),
                        size = Size(thumbLength, thicknessPx),
                        cornerRadius = cornerRadius,
                        alpha = animatedAlpha
                    )
                }
            }
        }
}
