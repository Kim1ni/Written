package com.kmp.written.ui.features.player.text

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.collectIsDraggedAsState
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.kmp.written.domain.player.models.ChapterPlayerState
import com.kmp.written.ui.components.modifiers.*
import com.kmp.written.ui.features.player.PlayerControlActions
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import written.shared.generated.resources.Res
import written.shared.generated.resources.ic_arrow_back
import written.shared.generated.resources.ic_arrow_downward
import written.shared.generated.resources.ic_arrow_upward
import written.shared.generated.resources.ic_pause
import written.shared.generated.resources.ic_play
import written.shared.generated.resources.ic_record_voice_order
import kotlin.math.abs
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

private val ChromeHideDelay = 2600.milliseconds
private val ColumnMaxWidth = 720.dp // reading column and bottom controls share this width

@Composable
fun ChapterTextView(
    playerState: ChapterPlayerState,
    playerControlActions: PlayerControlActions,
    onSentenceClick: (Int) -> Unit,
    onSpeedClick: () -> Unit,
    onVoiceClick: () -> Unit,
    onQueueClick: () -> Unit,
    onPreviousChapterClick: () -> Unit,
    onNextChapterClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sentences = playerState.sentences
    val currentSentenceIndex = playerState.currentSentenceIndex
    val isPlaying = playerState.isPlaying
    val currentChapterIndex = playerState.currentChapterIndex
    val totalChapters = playerState.totalChaptersInBook.coerceAtLeast(1)
    val progressFraction = if (playerState.totalDuration > Duration.ZERO) {
        (playerState.timeElapsed / playerState.totalDuration).toFloat().coerceIn(0f, 1f)
    } else 0f

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        onBackCompleted = onBackClick
    )

    val listState = rememberLazyListState()
    val density = LocalDensity.current

    // ---- Interaction state -------------------------------------------------------------
    // Any touch reveals the controls for a moment (only matters while playing).
    var touchCount by remember { mutableIntStateOf(0) }
    var isTouched by remember { mutableStateOf(false) }
    LaunchedEffect(touchCount) {
        if (touchCount == 0) return@LaunchedEffect
        isTouched = true
        delay(ChromeHideDelay)
        isTouched = false
    }

    // "detached" = the user scrolled away, so stop auto-following the current sentence.
    var detached by remember { mutableStateOf(false) }
    val isDragged by listState.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(isDragged) { if (isDragged) detached = true }
    LaunchedEffect(isPlaying) { if (isPlaying) detached = false }

    val isScrolling = detached && listState.isScrollInProgress
    val showChrome = !isPlaying || (isTouched && !isScrolling)
    val progressAlpha by animateFloatAsState(
        when {
            isPlaying && isScrolling -> 0f
            isPlaying && !isTouched -> 0.45f
            else -> 1f
        },
        label = "progressAlpha"
    )

    // Follow the current sentence unless the user has scrolled away.
    LaunchedEffect(currentSentenceIndex, detached) {
        if (!detached && currentSentenceIndex in sentences.indices) {
            val offsetPx = with(density) { -160.dp.roundToPx() }
            listState.animateScrollToItem(currentSentenceIndex, scrollOffset = offsetPx)
        }
    }

    // Where is the current sentence relative to what's on screen? (-1 above, 0 visible, 1 below)
    val currentDirection by remember(currentSentenceIndex) {
        derivedStateOf { currentSentenceDirection(listState, currentSentenceIndex) }
    }

    val torch = rememberTorchState(isPlaying = isPlaying, isSeeking = playerState.isSeeking) {
        torchTargetY(listState, currentSentenceIndex, density)
    }

    // ---- UI ----------------------------------------------------------------------------
    Box(
        modifier = modifier
            .fillMaxSize()
            .onKeyboardPlayback(isPlaying, playerControlActions)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    touchCount++
                }
            }
    ) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {}

        // The dark room covers the whole window. The torch is mounted at the reading
        // column's left edge, so its light spills outward instead of stopping at a seam.
        val columnMaxWidthPx = with(density) { ColumnMaxWidth.toPx() }
        Box(
            Modifier
                .fillMaxSize()
                .torchLight(torch) { width -> ((width - columnMaxWidthPx) / 2f).coerceAtLeast(0f) }
        ) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(top = 100.dp, bottom = 180.dp, start = 56.dp, end = 56.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = ColumnMaxWidth)
                    .align(Alignment.Center)
                    .fadingEdges(scrollableState = listState, orientation = Orientation.Vertical, length = 64.dp)
                    .onKeyboardScroll(listState, Orientation.Vertical)
            ) {
                itemsIndexed(sentences) { index, text ->
                    SentenceItem(
                        text = text,
                        isCurrent = index == currentSentenceIndex,
                        isPast = index < currentSentenceIndex,
                        isPlaying = isPlaying,
                        onClick = {
                            detached = false
                            onSentenceClick(index)
                        },
                    )
                }
            }
        }

        // Scrim: text fades out before it reaches the progress bar and controls.
        // It blends from the theme background (paused) to the room's darkness (playing).
        val background = MaterialTheme.colorScheme.background
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(200.dp)
                .drawBehind {
                    val end = lerp(background, Color(0xFF050301), torch.room * 0.9f)
                    drawRect(Brush.verticalGradient(listOf(Color.Transparent, end)))
                }
        )

        // Header
        AnimatedVisibility(
            visible = showChrome,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            TopBar(
                chapterTitle = playerState.currentChapter?.title.orEmpty(),
                chapterCount = "${currentChapterIndex + 1} / $totalChapters",
                onBackClick = onBackClick,
                onQueueClick = onQueueClick,
            )
        }

        // Previous / next chapter tabs on the screen edges
        val previousChapter = playerState.queue.getOrNull(currentChapterIndex - 1)
        val nextChapter = playerState.queue.getOrNull(currentChapterIndex + 1)

        val previousLabel = previousChapter?.title?.takeIf { it.isNotBlank() }?.let { "Prev · $it" }
            ?: "Prev · Chapter $currentChapterIndex"
        val nextLabel = nextChapter?.title?.takeIf { it.isNotBlank() }?.let { "Next · $it" }
            ?: "Next · Chapter ${currentChapterIndex + 2}"

        AnimatedVisibility(
            visible = showChrome && currentChapterIndex > 0,
            enter = fadeIn() + slideInHorizontally(initialOffsetX = { -it }),
            exit = fadeOut() + slideOutHorizontally(targetOffsetX = { -it }),
            modifier = Modifier.align(Alignment.CenterStart),
        ) {
            ChapterEdgeTab(label = previousLabel, onLeftEdge = true, onClick = onPreviousChapterClick)
        }
        AnimatedVisibility(
            visible = showChrome && currentChapterIndex < totalChapters - 1,
            enter = fadeIn() + slideInHorizontally(initialOffsetX = { it }),
            exit = fadeOut() + slideOutHorizontally(targetOffsetX = { it }),
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            ChapterEdgeTab(label = nextLabel, onLeftEdge = false, onClick = onNextChapterClick)
        }

        // Shown only after the user scrolls away from the current sentence
        AnimatedVisibility(
            visible = detached && currentDirection != 0,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 150.dp),
        ) {
            Surface(
                onClick = { detached = false },
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    val isAbove = currentDirection < 0
                    Icon(
                        painter = painterResource(if (isAbove) Res.drawable.ic_arrow_upward else Res.drawable.ic_arrow_downward),
                        contentDescription = if (isAbove) "Current sentence above" else "Current sentence below",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Current sentence",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Bottom: progress + controls
        Column(
            modifier = Modifier
                .widthIn(max = ColumnMaxWidth)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .align(Alignment.BottomCenter)
        ) {
            ProgressBlock(
                fraction = progressFraction,
                elapsed = playerState.timeElapsed,
                total = playerState.totalDuration,
                modifier = Modifier.alpha(progressAlpha),
            )
            Spacer(Modifier.height(12.dp))
            ControlsRow(
                voiceName = playerState.playbackVoice?.name.orEmpty(),
                speedText = "${playerState.playbackSpeed.toCleanString()}x",
                isPlaying = isPlaying,
                isSeeking = playerState.isSeeking,
                showSecondary = showChrome, // voice + speed hide while playing
                onVoiceClick = onVoiceClick,
                onSpeedClick = onSpeedClick,
                onPlayPauseClick = {
                    if (isPlaying) playerControlActions.onPausePress() else playerControlActions.onPlayPress()
                },
            )
            // TODO: "Swipe up: where you are" sheet (opens the queue)
        }
    }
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

    val alpha by animateFloatAsState(
        targetValue = if (dimmed) (if (isPast) 0.45f else 0.85f) else 1f,
        animationSpec = tween(350, easing = FastOutSlowInEasing),
        label = "sentenceAlpha"
    )
    val scale by animateFloatAsState(
        targetValue = if (dimmed) 0.82f else 1f,
        animationSpec = tween(350, easing = FastOutSlowInEasing),
        label = "sentenceScale"
    )
    val color by animateColorAsState(
        targetValue = if (dimmed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
        animationSpec = tween(350, easing = FastOutSlowInEasing),
        label = "sentenceColor"
    )

    // Paused: a slim strip in the left gutter marks the current sentence.
    val markerAlpha by animateFloatAsState(
        targetValue = if (!isPlaying && isCurrent) 1f else 0f,
        animationSpec = tween(250),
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

@Composable
private fun TopBar(
    chapterTitle: String,
    chapterCount: String,
    onBackClick: () -> Unit,
    onQueueClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBackClick,
            colors = IconButtonDefaults.iconButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurface,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_arrow_back),
                contentDescription = "Back"
            )
        }
        Surface(
            color = Color.Transparent,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
        ) {
            Text(
                text = chapterTitle.ifBlank { "Chapter" },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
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
                text = chapterCount,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }
    }
}

/** Vertical tab hugging a screen edge. Only the corners facing the content are rounded. */
@Composable
private fun ChapterEdgeTab(
    label: String,
    onLeftEdge: Boolean,
    onClick: () -> Unit,
) {
    val shape = if (onLeftEdge) {
        RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp)
    } else {
        RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .width(36.dp)
            .heightIn(max = 220.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .clickable(onClick = onClick)
            .padding(vertical = 20.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.verticalText(clockwise = !onLeftEdge)
        )
    }
}

@Composable
private fun ProgressBlock(
    fraction: Float,
    elapsed: Duration,
    total: Duration,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        LinearProgressIndicator(
            progress = { fraction },
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(elapsed.formatTime(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            val remaining = (total - elapsed).coerceAtLeast(Duration.ZERO)
            Text("-${remaining.formatTime()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ControlsRow(
    voiceName: String,
    speedText: String,
    isPlaying: Boolean,
    isSeeking: Boolean,
    showSecondary: Boolean,
    onVoiceClick: () -> Unit,
    onSpeedClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
) {
    val secondaryAlpha by animateFloatAsState(if (showSecondary) 1f else 0f, label = "secondaryAlpha")

    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedVisibility(visible = showSecondary, enter = fadeIn(), exit = fadeOut()) {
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
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(voiceName.ifBlank { "Voice" }, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Pushes the play pill to the right edge whether or not the voice chip is showing.
        Spacer(Modifier.weight(1f))

        // Play/pause stays put and visible; the pill background and speed label just fade.
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = secondaryAlpha),
            modifier = Modifier.alpha(if (isPlaying) 0.75f else 1f)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(4.dp)) {
                Surface(
                    onClick = onPlayPauseClick,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        if (isSeeking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Icon(
                                painter = painterResource(if (isPlaying) Res.drawable.ic_pause else Res.drawable.ic_play),
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
                // Always takes up its space (it only fades), so the play button never shifts.
                Text(
                    text = speedText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .alpha(secondaryAlpha)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(enabled = showSecondary, onClick = onSpeedClick)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }
    }
}

/** -1 = current sentence is above the viewport, 1 = below, 0 = on screen. */
private fun currentSentenceDirection(state: LazyListState, index: Int): Int {
    val visible = state.layoutInfo.visibleItemsInfo
    if (visible.isEmpty()) return 0
    return when {
        index < visible.first().index -> -1
        index > visible.last().index -> 1
        else -> 0
    }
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

private fun Float.toCleanString(): String {
    val rounded = (this * 100).toInt() / 100f
    return if (rounded % 1f == 0f) rounded.toInt().toString() else rounded.toString()
}

private fun Duration.formatTime(): String {
    val hours = inWholeHours
    val minutes = inWholeMinutes % 60
    val seconds = inWholeSeconds % 60
    return if (hours > 0) {
        "$hours:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    } else {
        "$minutes:${seconds.toString().padStart(2, '0')}"
    }
}