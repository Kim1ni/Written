package com.kmp.written.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.navigation3.runtime.MetadataScope
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.NavDisplay

/**
 * Helper to shorten custom navigation per [AppRoute] entry.
 */
fun MetadataScope.motion(forward: () -> ContentTransform, back: () -> ContentTransform) {
    put(NavDisplay.TransitionKey, spec(forward))
    put(NavDisplay.PopTransitionKey, spec(back))
    put(NavDisplay.PredictivePopTransitionKey, predictiveSpec(back))
}

private fun spec(transition: () -> ContentTransform): AnimatedContentTransitionScope<Scene<*>>.() -> ContentTransform =
    { transition() }

private fun predictiveSpec(transition: () -> ContentTransform): AnimatedContentTransitionScope<Scene<*>>.(Int) -> ContentTransform =
    { transition() }