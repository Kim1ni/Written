package com.kmp.written.ui.features.player.text

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.kmp.written.domain.player.models.ChapterPlayerState
import com.kmp.written.ui.components.modifiers.fadingEdges
import com.kmp.written.ui.components.modifiers.onKeyboardPlayback
import com.kmp.written.ui.features.player.PlayerControlActions
import org.jetbrains.compose.resources.painterResource
import written.shared.generated.resources.Res
import written.shared.generated.resources.ic_arrow_back
import written.shared.generated.resources.ic_pause
import written.shared.generated.resources.ic_play
import written.shared.generated.resources.ic_record_voice_order
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun ChapterTextView(
    playerState: ChapterPlayerState,
    playerControlActions: PlayerControlActions,
    onSentenceClick: (Int) -> Unit,
    onSpeedClick: () -> Unit,
    onVoiceClick: () -> Unit,
    onQueueClick: () -> Unit = {},
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chapterTitle = playerState.currentChapter?.title ?: "Chapter"
    val sentences = playerState.sentences
    val currentSentenceIndex = playerState.currentSentenceIndex
    val isPlaying = playerState.isPlaying
    val isSeeking = playerState.isSeeking
    val timeElapsed = playerState.timeElapsed
    val totalDuration = playerState.totalDuration
    val selectedVoiceName = playerState.playbackVoice?.name ?: "Voice"
    val playbackSpeed = playerState.playbackSpeed
    val currentChapterIndex = playerState.currentChapterIndex
    val totalChaptersCount = playerState.totalChaptersInBook
    val progressFraction = if (totalDuration > Duration.ZERO) {
        (timeElapsed / totalDuration).toFloat().coerceIn(0f, 1f)
    } else 0f

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        onBackCompleted = onBackClick
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .onKeyboardPlayback(isPlaying, playerControlActions)
    ) {
        // LAYER 1: Background
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxSize()
        ) {}

        // LAYER 2: Sentence List with Fading Edges
        val listState = rememberLazyListState()
        val density = LocalDensity.current

        LaunchedEffect(currentSentenceIndex) {
            if (sentences.isNotEmpty() && (currentSentenceIndex in sentences.indices)) {
                val offsetPx = with(density) { -160.dp.roundToPx() }
                listState.animateScrollToItem(currentSentenceIndex, scrollOffset = offsetPx)
            }
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = 100.dp, bottom = 180.dp, start = 24.dp, end = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .fadingEdges(
                    scrollableState = listState,
                    orientation = Orientation.Vertical,
                    length = 64.dp
                )
        ) {
            itemsIndexed(sentences) { index, text ->
                val isCurrent = (index == currentSentenceIndex)
                val isPast = (index < currentSentenceIndex)

                val targetAlpha = if (isCurrent) 1.0f else if (isPast) 0.45f else 0.85f
                val targetScale = if (isCurrent) 1.0f else 0.82f

                val animatedAlpha by animateFloatAsState(
                    targetValue = targetAlpha,
                    animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
                    label = "sentenceAlpha"
                )
                val animatedScale by animateFloatAsState(
                    targetValue = targetScale,
                    animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
                    label = "sentenceScale"
                )
                val animatedColor by animateColorAsState(
                    targetValue = if (isCurrent) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
                    label = "sentenceColor"
                )

                Text(
                    text = text,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 22.sp,
                        lineHeight = 32.sp
                    ),
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                    color = animatedColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = animatedAlpha
                            scaleX = animatedScale
                            scaleY = animatedScale
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSentenceClick(index) }
                        .padding(vertical = 4.dp)
                )
            }
        }

        // LAYER 3: Overlay Controls (Top & Bottom)
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(
                    painter = painterResource(Res.drawable.ic_arrow_back),
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
            ) {
                Text(
                    text = chapterTitle.ifBlank { "Chapter" },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }

            Surface(
                onClick = onQueueClick,
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = "${currentChapterIndex + 1} / ${totalChaptersCount.coerceAtLeast(1)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }

        // Bottom Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .align(Alignment.BottomCenter)
        ) {
            // Seekbar and Timers
            Column(modifier = Modifier.fillMaxWidth()) {
                var sliderPosition by remember(progressFraction) { mutableStateOf<Float?>(null) }
                val currentFraction = sliderPosition ?: progressFraction

                Slider(
                    value = currentFraction,
                    onValueChange = {
                        sliderPosition = it
                        playerControlActions.onSeekingStarted()
                    },
                    onValueChangeFinished = {
                        sliderPosition?.let { fraction ->
                            if (totalDuration > Duration.ZERO) {
                                val targetMs = (totalDuration.inWholeMilliseconds * fraction.coerceIn(0f, 1f)).toLong()
                                playerControlActions.onSeekingFinished(targetMs.milliseconds)
                            }
                        }
                        sliderPosition = null
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = timeElapsed.formatTime(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val remaining = (totalDuration - timeElapsed).coerceAtLeast(Duration.ZERO)
                    Text(
                        text = "-${remaining.formatTime()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Voice & Play/Pause/Speed Bar
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onVoiceClick,
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_record_voice_order),
                            contentDescription = "Voice",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = selectedVoiceName.ifBlank { "Voice" },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(4.dp)
                    ) {
                        Surface(
                            onClick = {
                                if (isPlaying) playerControlActions.onPausePress() else playerControlActions.onPlayPress()
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                if (isSeeking) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.5.dp
                                    )
                                } else {
                                    Icon(
                                        painter = painterResource(
                                            if (isPlaying) Res.drawable.ic_pause else Res.drawable.ic_play
                                        ),
                                        contentDescription = if (isPlaying) "Pause" else "Play",
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = onSpeedClick,
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Transparent,
                            modifier = Modifier.clickable { onSpeedClick() }
                        ) {
                            Text(
                                text = "${playbackSpeed.toCleanString()}x",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun Float.toCleanString(): String {
    val rounded = (this * 100).toInt() / 100f
    return if (rounded % 1f == 0f) rounded.toInt().toString() else rounded.toString()
}

private fun Duration.formatTime(): String {
    val remainingHours = inWholeHours % 60
    val remainingMinutes = inWholeMinutes % 60
    val remainingSeconds = inWholeSeconds % 60

    return if (remainingHours > 0) {
        "$remainingHours:${remainingMinutes.toString().padStart(2, '0')}:${remainingSeconds.toString().padStart(2, '0')}"
    } else {
        "${remainingMinutes}:${remainingSeconds.toString().padStart(2, '0')}"
    }
}
