package com.kmp.written.ui.features.player.text

import androidx.compose.animation.animateColor
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kmp.written.domain.player.models.ChapterPlayerState
import com.kmp.written.ui.components.modifiers.rememberTorchState
import kotlin.math.abs

/**
 * Colours for the natural light and darkness
 */
private val DARKNESS = Color.Black
private val ROOM_LIGHT = Color(0xFFFFD070) // Meant to be constant
private val WARM_INK = Color(0xFFECE2D0)
private val WARM_MUTED_INK = Color(0xFFC4B49E)

@Composable
fun ChapterText(
    playerState: ChapterPlayerState
) {
    val density = LocalDensity.current
    val scheme = MaterialTheme.colorScheme

    val listState = rememberLazyListState()
    val torchState = rememberTorchState(
        playerState.isPlaying,
        playerState.isSeeking
    ) {
        torchTargetY(
            state = listState,
            currentIndex = playerState.currentSentenceIndex,
            density = density
        )
    }

    val playbackTransition = updateTransition(
        targetState = playerState.isPlaying,
        label = "playbackTransition"
    )
    val seekingTransition = updateTransition(
        targetState = playerState.isSeeking,
        label = "seekingTransition"
    )
    val scrollingTransition = updateTransition(
        targetState = listState.isScrollInProgress,
        label = "scrollingTransition"
    )

    val roomMix = (torchState.room * 0.9f).coerceIn(0f, 1f)
    val lampWarmth = (torchState.room * torchState.lum).coerceIn(0f, 1f)

    val roomDarkness by playbackTransition.animateFloat {
        if (it) 1f else 0f
    }

    val darkRoomSurface = lerp(DARKNESS, ROOM_LIGHT, 0.08f)
    val darkPillSurface = lerp(DARKNESS, ROOM_LIGHT, 0.14f + 0.06f * torchState.lum)

    /*
       -------------------Colors----------------------
     */

    /**
     * Colours for the overlay harbouring the HUD and Nav buttons
     * These include: Chapter Text, Timer Text
     */
    val overlayContentColor by playbackTransition.animateColor {
        if (it) lerp(scheme.onSurfaceVariant, WARM_MUTED_INK, 0.85f)
        else scheme.onSurfaceVariant
    }
    val overlayContainerColor by playbackTransition.animateColor {
        if (it) lerp(scheme.surface, darkRoomSurface, 0.9f)
        else scheme.surface
    }

    /**
     * Elevation for all floating buttons (HUD and Navigation Related)
     */
    val buttonContentElevation by playbackTransition.animateDp {
        if (it) 1.dp else 4.dp
    }

    /**
     * HUD Buttons - Navigate Back, Toggle Chapter Visibility, Voice Selection,
     * and Playback/Speed Control buttons.
     */
    val hudButtonContentColor by playbackTransition.animateColor {
        if (it) lerp(scheme.onSurfaceVariant, WARM_INK, 0.85f)
        else scheme.onSurfaceVariant
    }
    val hudButtonContainerColor by playbackTransition.animateColor {
        if (it) lerp(scheme.surfaceContainerHigh, darkPillSurface, 0.88f)
        else scheme.surfaceContainerHigh
    }

    /**
     * Navigation Buttons - Previous, Next, Current Sentence
     */
    val navigationButtonContentColor by playbackTransition.animateColor {
        if (it) lerp(scheme.onSecondaryContainer, WARM_INK, 0.85f)
        else scheme.onSecondaryContainer
    }
    val navigationButtonContainerColor by playbackTransition.animateColor {
        if (it) lerp(scheme.secondaryContainer, darkPillSurface, 0.88f)
        else scheme.secondaryContainer
    }

    /**
     * The colours for the one linear progress bar indicator
     */
    val progressBarIndicatorColor by playbackTransition.animateColor {
        if (it) lerp(scheme.primary, ROOM_LIGHT, 0.25f + 0.1f * lampWarmth)
        else scheme.primary
    }
    val progressBarTrackColor by playbackTransition.animateColor {
        if (it) WARM_INK.copy(alpha = 0.16f)
        else scheme.onSurface.copy(alpha = 0.15f)
    }

    /**
     * The colours for the Playback Control (Play/Pause) Button
     */
    val playButtonContentColor by playbackTransition.animateColor {
        if (it) lerp(scheme.onTertiaryContainer, WARM_INK, 0.6f)
        else scheme.onPrimary
    }
    val playButtonContainerColor by playbackTransition.animateColor {
        if (it) lerp(scheme.tertiaryContainer, darkPillSurface, 0.65f)
        else scheme.primary
    }

    /**
     * Sentence
     */
    val pastSentenceAlpha by playbackTransition.animateFloat {
        if (it) 0.45f else 1f
    }

    // Keep references in scope while wiring child composables
    val _seeking = seekingTransition.currentState
    val _scrolling = scrollingTransition.currentState
    val _mix = roomMix
    val _darkness = roomDarkness
    val _pastAlpha = pastSentenceAlpha
    val _colors = listOf(
        overlayContentColor,
        overlayContainerColor,
        buttonContentElevation,
        hudButtonContentColor,
        hudButtonContainerColor,
        navigationButtonContentColor,
        navigationButtonContainerColor,
        progressBarIndicatorColor,
        progressBarTrackColor,
        playButtonContentColor,
        playButtonContainerColor,
    )
}

@Composable
private fun SentenceItem(
    text: String,
    isCurrent: Boolean,
    isPast: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
) {
    // When paused every sentence looks the same. When playing, the current one stands out.
    val emphasized = isPlaying && isCurrent
    val dimmed = isPlaying && !isCurrent
    val motionScheme = MaterialTheme.motionScheme

    val dimmingTransition = updateTransition(
        targetState = dimmed,
        label = "dimmingTransition"
    )

    val dimmedAlphaTarget = if (isPast) 0.45f else 0.85f

    /**
     * Attributes of an item in the sentence list
     */
    val alpha by dimmingTransition.animateFloat(
        transitionSpec = { motionScheme.defaultEffectsSpec() },
        label = "sentenceAlpha"
    ) { isDimmed ->
        if (isDimmed) dimmedAlphaTarget else 1f
    }
    val scale by dimmingTransition.animateFloat(
        transitionSpec = { motionScheme.defaultSpatialSpec() },
        label = "sentenceScale"
    ) { isDimmed ->
        if (isDimmed) 0.92f else 1f
    }
    val color by dimmingTransition.animateColor(
        transitionSpec = { motionScheme.defaultEffectsSpec() },
        label = "sentenceColor"
    ) { isDimmed ->
        if (isDimmed) MaterialTheme.colorScheme.onSurfaceVariant
        else MaterialTheme.colorScheme.onBackground
    }

    /**
     * Paused: A slim strip in the left gutter marking the current sentence
     */
    val markerAlpha by animateFloatAsState(
        targetValue = if (!isPlaying && isCurrent) 1f else 0f,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "sentenceMarker"
    )
    val markerColor = MaterialTheme.colorScheme.primary

    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(fontSize = 22.sp, lineHeight = 32.sp),
        fontWeight = if (emphasized) FontWeight.Bold else FontWeight.Normal,
        color = color,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                this.alpha = alpha
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0f, 0.5f)
            }
            .drawBehind {
                if (markerAlpha > 0f) {
                    drawRoundRect(
                        color = markerColor.copy(alpha = markerAlpha),
                        topLeft = Offset(-14.dp.toPx(), 4.dp.toPx()),
                        size = Size(3.dp.toPx(), size.height - 8.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx()),
                    )
                }
            }
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    )
}

/** Where the torch points: the current sentence if comfortably on screen, else the reading line. */
private fun torchTargetY(state: LazyListState, currentIndex: Int, density: Density): Float {
    val info = state.layoutInfo
    val items = info.visibleItemsInfo
    if (items.isEmpty()) return Float.NaN

    val viewportHeight = info.viewportSize.height.toFloat()
    // Item offsets are measured from the start of the padded content, where the viewport
    // starts at viewportStartOffset (= -top contentPadding). Subtract it to get real screen Y.
    fun center(item: LazyListItemInfo) = item.offset - info.viewportStartOffset + item.size / 2f

    val low = with(density) { 40.dp.toPx() }
    val high = viewportHeight - with(density) { 150.dp.toPx() }

    val current = items.firstOrNull { it.index == currentIndex }
    if (current != null && center(current) in low..high) return center(current)
    return center(items.minBy { abs(center(it) - viewportHeight * 0.42f) })
}