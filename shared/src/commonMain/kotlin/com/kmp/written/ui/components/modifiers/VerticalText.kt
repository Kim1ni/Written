package com.kmp.written.ui.components.modifiers

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints

/**
 * Rotates its content 90 degrees and swaps the layout size to match,
 * so a Text laid out like this takes up (height x width) of the unrotated text.
 *
 * clockwise = true  -> reads top to bottom (use on a right-edge tab)
 * clockwise = false -> reads bottom to top (use on a left-edge tab)
 */
fun Modifier.verticalText(clockwise: Boolean = true): Modifier = layout { measurable, constraints ->
    // Measure as if the axes were swapped, so the text wraps/ellipsizes along its real length.
    val placeable = measurable.measure(
        Constraints(
            minWidth = constraints.minHeight,
            maxWidth = constraints.maxHeight,
            minHeight = constraints.minWidth,
            maxHeight = constraints.maxWidth,
        )
    )
    layout(placeable.height, placeable.width) {
        // Put the unrotated box's centre on the centre of the rotated box, then rotate around it.
        placeable.placeWithLayer(
            x = (placeable.height - placeable.width) / 2,
            y = (placeable.width - placeable.height) / 2,
        ) {
            rotationZ = if (clockwise) 90f else -90f
        }
    }
}