package com.kmp.written.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.IntOffset
import androidx.navigation3.scene.Scene

private fun <T : Any> Scene<T>.isTopLevelScreen(): Boolean {
    val key = entries.last().contentKey
    return key is TopLevelRoute
}

private fun <T : Any> AnimatedContentTransitionScope<Scene<T>>.isTopLevelNavigation(): Boolean =
    initialState.isTopLevelScreen() && targetState.isTopLevelScreen()

private fun fade(motionScheme: MotionScheme): ContentTransform {
    // Effects specs have zero overshoot/bounce, ideal for opacity transitions
    val enterSpec = motionScheme.defaultEffectsSpec<Float>()
    val exitSpec = motionScheme.fastEffectsSpec<Float>()

    return fadeIn(animationSpec = enterSpec) togetherWith
            fadeOut(animationSpec = exitSpec)
}

private fun slideForward(motionScheme: MotionScheme): ContentTransform {
    // Spatial specs allow natural spring physics and handle rapid interruptions smoothly
    val spatialSpec = motionScheme.defaultSpatialSpec<IntOffset>()
    val effectsSpec = motionScheme.defaultEffectsSpec<Float>()

    return (slideInHorizontally(animationSpec = spatialSpec) { it } +
            fadeIn(animationSpec = effectsSpec)) togetherWith
            (slideOutHorizontally(animationSpec = spatialSpec) { -it / 4 } +
                    fadeOut(animationSpec = effectsSpec))
}

private fun slideBack(motionScheme: MotionScheme): ContentTransform {
    val spatialSpec = motionScheme.defaultSpatialSpec<IntOffset>()
    val effectsSpec = motionScheme.defaultEffectsSpec<Float>()

    return (slideInHorizontally(animationSpec = spatialSpec) { -it / 4 } +
            fadeIn(animationSpec = effectsSpec)) togetherWith
            (slideOutHorizontally(animationSpec = spatialSpec) { it } +
                    fadeOut(animationSpec = effectsSpec))
}

fun slideUp(motionScheme: MotionScheme): ContentTransform {
    val spatialSpec = motionScheme.defaultSpatialSpec<IntOffset>()
    val effectsSpec = motionScheme.defaultEffectsSpec<Float>()

    return (slideInVertically(animationSpec = spatialSpec) { it } +
            fadeIn(animationSpec = effectsSpec)) togetherWith
            (slideOutVertically(animationSpec = spatialSpec) { -it / 4 } +
                    fadeOut(animationSpec = effectsSpec))
}

fun slideDown(motionScheme: MotionScheme): ContentTransform {
    val spatialSpec = motionScheme.defaultSpatialSpec<IntOffset>()
    val effectsSpec = motionScheme.defaultEffectsSpec<Float>()

    return (slideInVertically(animationSpec = spatialSpec) { -it / 4 } +
            fadeIn(animationSpec = effectsSpec)) togetherWith
            (slideOutVertically(animationSpec = spatialSpec) { it } +
                    fadeOut(animationSpec = effectsSpec))
}

private fun predictiveBack(motionScheme: MotionScheme): ContentTransform {
    val spatialScaleSpec = motionScheme.defaultSpatialSpec<Float>()
    val spatialSlideSpec = motionScheme.defaultSpatialSpec<IntOffset>()
    val effectsSpec = motionScheme.defaultEffectsSpec<Float>()

    // Scales down the outgoing screen to 90% as the user scrubs the back gesture,
    // matching Android's native predictive back feel.
    return (slideInHorizontally(animationSpec = spatialSlideSpec) { -it / 6 } +
            fadeIn(animationSpec = effectsSpec)) togetherWith
            (scaleOut(animationSpec = spatialScaleSpec, targetScale = 0.9f) +
                    fadeOut(animationSpec = effectsSpec))
}

@Composable
fun <T : Any> defaultForwardTransition(): AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform {
    val motionScheme = MaterialTheme.motionScheme
    return {
        if (isTopLevelNavigation()) fade(motionScheme) else slideForward(motionScheme)
    }
}

@Composable
fun <T : Any> defaultBackTransition(): AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform {
    val motionScheme = MaterialTheme.motionScheme
    return {
        if (isTopLevelNavigation()) fade(motionScheme) else slideBack(motionScheme)
    }
}

@Composable
fun <T : Any> defaultPredictiveBackTransition(): AnimatedContentTransitionScope<Scene<T>>.(Int) -> ContentTransform {
    val motionScheme = MaterialTheme.motionScheme
    return {
        if (isTopLevelNavigation()) fade(motionScheme) else predictiveBack(motionScheme)
    }
}
