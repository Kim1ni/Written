package com.kmp.written.ui.features.player.text

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import kotlin.math.abs

/** Soft, slow spring: no hard stop, gentle settle. Raise dampingRatio to 1f for zero overshoot. */
val ExpressiveScrollSpec: AnimationSpec<Float> = spring(
    dampingRatio = 0.9f,
    stiffness = 100f, // Spring.StiffnessLow is 200f; lower = slower
)

/**
 * Slower, springier drop-in for [LazyListState.animateScrollToItem].
 * [scrollOffset] has the same meaning as the stock function (negative = item rests below the top edge).
 */
suspend fun LazyListState.animateScrollToItemExpressive(
    index: Int,
    scrollOffset: Int = 0,
    animationSpec: AnimationSpec<Float> = ExpressiveScrollSpec,
    maxAnimatedItems: Int = 5,
) {
    val total = layoutInfo.totalItemsCount
    if (total == 0) return
    val target = index.coerceIn(0, total - 1)

    fun targetInfo() = layoutInfo.visibleItemsInfo.firstOrNull { it.index == target }

    // Far away: snap to a staging spot a few items short of the target, then glide the rest.
    if (targetInfo() == null) {
        val visible = layoutInfo.visibleItemsInfo
        if (visible.isNotEmpty()) {
            when {
                target > visible.last().index + maxAnimatedItems ->
                    scrollToItem((target - maxAnimatedItems).coerceAtLeast(0), scrollOffset)
                target < visible.first().index - maxAnimatedItems ->
                    scrollToItem((target + maxAnimatedItems).coerceAtMost(total - 1), scrollOffset)
            }
        }
    }

    val info = layoutInfo
    val visible = info.visibleItemsInfo
    if (visible.isEmpty()) {
        scrollToItem(target, scrollOffset)
        return
    }

    val exact = targetInfo()
    val distance = if (exact != null) {
        (exact.offset + scrollOffset).toFloat()
    } else {
        // Not composed yet: estimate from the nearest visible item and the average item height.
        val avg = visible.sumOf { it.size } / visible.size + info.mainAxisItemSpacing
        val anchor = if (target > visible.last().index) visible.last() else visible.first()
        (anchor.offset + (target - anchor.index) * avg + scrollOffset).toFloat()
    }

    animateScrollBy(distance, animationSpec)

    // Correct any residual error left by the estimate.
    targetInfo()?.let { item ->
        val error = (item.offset + scrollOffset).toFloat()
        if (abs(error) > 1f) scrollBy(error)
    }
}