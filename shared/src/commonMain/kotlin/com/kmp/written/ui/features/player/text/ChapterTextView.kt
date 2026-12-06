package com.kmp.written.ui.features.player.text

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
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
import com.kmp.written.ui.components.modifiers.fadingEdges
import com.kmp.written.ui.components.modifiers.onKeyboardPlayback
import com.kmp.written.ui.components.modifiers.onKeyboardScroll
import com.kmp.written.ui.components.modifiers.rememberTorchState
import com.kmp.written.ui.components.modifiers.torchLight
import com.kmp.written.ui.components.modifiers.verticalText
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
private val HudElevation = 4.dp
private val HudButtonHeight = ButtonDefaults.MediumContainerHeight

private val TorchRoomDark = Color(0xFF050301)
private val TorchHudSurface = Color(0xFF231F1A)
private val TorchHudContent = Color(0xFFE8E0D5)
private val TorchTabSurface = Color(0xFF3A3122)
private val TorchTabContent = Color(0xFFE8D5A8)

@Composable
fun ChapterTextView(
    playerState: ChapterPlayerState,
    playerControlActions: PlayerControlActions,
    onSentenceClick: (Int) -> Unit,
    onSpeedClick: () -> Unit,
    onVoiceClick: () -> Unit,
    onQueueClick: () -> Unit,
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

    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    // "detached" = the user scrolled away, so stop auto-following the current sentence.
    var detached by remember { mutableStateOf(false) }
    val isDragged by listState.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(isDragged) { if (isDragged) detached = true }
    LaunchedEffect(isPlaying) { if (isPlaying) detached = false }

    var showEndCountdown by remember(currentChapterIndex) { mutableStateOf(false) }
    LaunchedEffect(playerState.isChapterCompleted, progressFraction, isPlaying) {
        if ((playerState.isChapterCompleted || progressFraction >= 0.999f) && !isPlaying && currentChapterIndex < totalChapters - 1) {
            showEndCountdown = true
        }
    }

    var dragDeltaY by remember { mutableFloatStateOf(0f) }
    val isAtTop = remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
        }
    }
    val isAtBottom = remember {
        derivedStateOf {
            val visible = listState.layoutInfo.visibleItemsInfo
            visible.isNotEmpty() && visible.last().index == sentences.lastIndex
        }
    }

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput) {
                    if (isAtTop.value && available.y > 0f) {
                        dragDeltaY = (dragDeltaY + available.y).coerceAtMost(350f)
                    } else if (isAtBottom.value && available.y < 0f) {
                        dragDeltaY = (dragDeltaY + available.y).coerceAtLeast(-350f)
                    }
                }
                return Offset.Zero
            }
        }
    }

    val topPullFraction = if (isAtTop.value && dragDeltaY > 0f) {
        (dragDeltaY / 300f).coerceIn(0f, 1f)
    } else 0f

    val bottomPullFraction = if (isAtBottom.value && dragDeltaY < 0f) {
        (-dragDeltaY / 300f).coerceIn(0f, 1f)
    } else 0f

    val topArrowRotation = 0f - (90f * topPullFraction)
    val bottomArrowRotation = 180f - (90f * bottomPullFraction)

    LaunchedEffect(isDragged) {
        if (!isDragged) {
            if (topPullFraction >= 0.8f && currentChapterIndex > 0) {
                playerControlActions.onPrevious()
            } else if (bottomPullFraction >= 0.8f && currentChapterIndex < totalChapters - 1) {
                playerControlActions.onNext()
            }
            dragDeltaY = 0f
        }
    }

    val isScrolling = detached && listState.isScrollInProgress
    val showChrome = !isPlaying || ((isTouched || isHovered) && !isScrolling)
    val chromeAlpha by animateFloatAsState(
        targetValue = if (showChrome) 1f else 0f,
        label = "chromeAlpha"
    )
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
            listState.animateScrollToItemExpressive(currentSentenceIndex, offsetPx)
        }
    }

    // Where is the current sentence relative to what's on screen? (-1 above, 0 visible, 1 below)
    val currentDirection by remember(currentSentenceIndex) {
        derivedStateOf { currentSentenceDirection(listState, currentSentenceIndex) }
    }

    val torch = rememberTorchState(isPlaying = isPlaying, isSeeking = playerState.isSeeking) {
        torchTargetY(listState, currentSentenceIndex, density)
    }

    // Torch-reactive HUD palette: smoothly shifts from light theme to warm dark charcoal.
    val roomMix = (torch.room * 0.9f).coerceIn(0f, 1f)
    val hudSurfaceColor = lerp(MaterialTheme.colorScheme.surfaceContainerHigh, TorchHudSurface, roomMix)
    val hudContentColor = lerp(MaterialTheme.colorScheme.onSurface, TorchHudContent, roomMix)
    val hudTimeColor = lerp(MaterialTheme.colorScheme.onSurfaceVariant, TorchHudContent.copy(alpha = 0.72f), roomMix)
    val hudTrackColor = lerp(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f), Color.White.copy(alpha = 0.18f), torch.room)
    val tabSurfaceColor = lerp(MaterialTheme.colorScheme.secondaryContainer, TorchTabSurface, roomMix)
    val tabContentColor = lerp(MaterialTheme.colorScheme.onSecondaryContainer, TorchTabContent, roomMix)

    // ---- UI ----------------------------------------------------------------------------
    Box(
        modifier = modifier
            .fillMaxSize()
            .hoverable(interactionSource)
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
                    .nestedScroll(nestedScrollConnection)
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

        val background = MaterialTheme.colorScheme.background

        // Top scrim: melts scrolling text cleanly behind the floating header.
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(96.dp)
                .drawBehind {
                    if (chromeAlpha > 0f) {
                        val edge = lerp(background, TorchRoomDark, roomMix)
                        drawRect(
                            Brush.verticalGradient(
                                0.0f to edge.copy(alpha = chromeAlpha),
                                0.55f to edge.copy(alpha = 0.8f * chromeAlpha),
                                1.0f to Color.Transparent,
                            )
                        )
                    }
                }
        )

        // Bottom scrim: fades text out BEFORE it crosses the progress bar and controls.
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(210.dp)
                .drawBehind {
                    val edge = lerp(background, TorchRoomDark, roomMix)
                    drawRect(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.42f to edge.copy(alpha = 0.85f),
                            0.72f to edge,
                            1.0f to edge,
                        )
                    )
                }
        )

        // Header
        AnimatedVisibility(
            visible = showChrome,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            TopBar(
                chapterTitle = playerState.currentChapter?.title.orEmpty(),
                chapterCount = "${currentChapterIndex + 1} / $totalChapters",
                surfaceColor = hudSurfaceColor,
                contentColor = hudContentColor,
                onBackClick = onBackClick,
                onQueueClick = onQueueClick,
            )
        }

        // Previous / next chapter tabs on the screen edges
        val currentQueueIndex = remember(playerState.currentChapter, playerState.queue) {
            val chapter = playerState.currentChapter
            if (chapter != null) {
                playerState.queue.indexOfFirst { it.uid == chapter.uid }.takeIf { it != -1 } ?: chapter.index
            } else 0
        }

        val previousChapter = playerState.queue.getOrNull(currentQueueIndex - 1)
        val nextChapter = playerState.queue.getOrNull(currentQueueIndex + 1)

        val previousLabel = previousChapter?.title?.takeIf { it.isNotBlank() }?.let { "Prev · $it" }
            ?: "Prev · Chapter $currentQueueIndex"
        val nextLabel = nextChapter?.title?.takeIf { it.isNotBlank() }?.let { "Next · $it" }
            ?: "Next · Chapter ${currentQueueIndex + 2}"

        AnimatedVisibility(
            visible = showChrome && previousChapter != null,
            enter = fadeIn() + slideInHorizontally(initialOffsetX = { -it }),
            exit = fadeOut() + slideOutHorizontally(targetOffsetX = { -it }),
            modifier = Modifier.align(Alignment.CenterStart),
        ) {
            ChapterEdgeTab(
                label = previousLabel,
                onLeftEdge = true,
                containerColor = tabSurfaceColor,
                contentColor = tabContentColor,
                onClick = playerControlActions.onPrevious,
            )
        }
        AnimatedVisibility(
            visible = showChrome && nextChapter != null,
            enter = fadeIn() + slideInHorizontally(initialOffsetX = { it }),
            exit = fadeOut() + slideOutHorizontally(targetOffsetX = { it }),
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            ChapterEdgeTab(
                label = nextLabel,
                onLeftEdge = false,
                containerColor = tabSurfaceColor,
                contentColor = tabContentColor,
                onClick = playerControlActions.onNext,
            )
        }

        // Top Drag-to-Navigate Indicator (Previous Chapter)
        AnimatedVisibility(
            visible = topPullFraction > 0.05f && currentChapterIndex > 0,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 80.dp)
        ) {
            DragNavigateIndicator(
                rotationDegrees = topArrowRotation,
                label = if (topPullFraction >= 0.85f) "Release for Previous Chapter" else "Pull for Previous Chapter",
                surfaceColor = hudSurfaceColor,
                contentColor = hudContentColor
            )
        }

        // Bottom Drag-to-Navigate Indicator (Next Chapter)
        AnimatedVisibility(
            visible = bottomPullFraction > 0.05f && currentChapterIndex < totalChapters - 1,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 160.dp)
        ) {
            DragNavigateIndicator(
                rotationDegrees = bottomArrowRotation,
                label = if (bottomPullFraction >= 0.85f) "Release for Next Chapter" else "Pull for Next Chapter",
                surfaceColor = hudSurfaceColor,
                contentColor = hudContentColor
            )
        }

        // Shown only after the user scrolls away from the current sentence
        AnimatedVisibility(
            visible = detached && currentDirection != 0 && topPullFraction <= 0.05f && bottomPullFraction <= 0.05f,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 150.dp),
        ) {
            Surface(
                onClick = { detached = false },
                shape = RoundedCornerShape(50),
                color = hudSurfaceColor,
                contentColor = hudContentColor,
                shadowElevation = HudElevation,
                modifier = Modifier.height(HudButtonHeight)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp)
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
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .align(Alignment.BottomCenter)
        ) {
            ProgressBlock(
                fraction = progressFraction,
                elapsed = playerState.timeElapsed,
                total = playerState.totalDuration,
                trackColor = hudTrackColor,
                timeColor = hudTimeColor,
                isPlaying = isPlaying,
                modifier = Modifier.alpha(progressAlpha),
            )
            Spacer(Modifier.height(12.dp))
            ControlsRow(
                voiceName = playerState.playbackVoice?.name.orEmpty(),
                speedText = "${playerState.playbackSpeed.toCleanString()}x",
                isPlaying = isPlaying,
                isSeeking = playerState.isSeeking,
                showSecondary = showChrome, // voice + speed hide while playing
                surfaceColor = hudSurfaceColor,
                contentColor = hudContentColor,
                onVoiceClick = onVoiceClick,
                onSpeedClick = onSpeedClick,
                onPlayPauseClick = {
                    if (isPlaying) playerControlActions.onPausePress() else playerControlActions.onPlayPress()
                },
            )
            // TODO: "Swipe up: where you are" sheet (opens the queue)
        }

        if (showEndCountdown) {
            val nextChapter = playerState.queue.getOrNull(currentQueueIndex + 1)
            ChapterEndCountdownOverlay(
                finishedChapterTitle = playerState.currentChapter?.title.orEmpty(),
                currentChapterIndex = currentQueueIndex,
                totalChapters = totalChapters,
                nextChapterTitle = nextChapter?.title?.ifBlank { "Chapter ${currentQueueIndex + 2}" } ?: "Chapter ${currentQueueIndex + 2}",
                nextChapterSubtitle = nextChapter?.bookName.orEmpty(),
                onStartNext = {
                    showEndCountdown = false
                    playerControlActions.onNext()
                },
                onStopHere = {
                    showEndCountdown = false
                    playerControlActions.onPausePress()
                }
            )
        }
    }
}

@Composable
private fun DragNavigateIndicator(
    rotationDegrees: Float,
    label: String,
    surfaceColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = surfaceColor,
        contentColor = contentColor,
        shadowElevation = HudElevation,
        modifier = modifier.height(HudButtonHeight)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_arrow_upward),
                contentDescription = label,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = rotationDegrees }
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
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

@Composable
private fun TopBar(
    chapterTitle: String,
    chapterCount: String,
    surfaceColor: Color,
    contentColor: Color,
    onBackClick: () -> Unit,
    onQueueClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onBackClick,
            shape = CircleShape,
            shadowElevation = HudElevation,
            color = surfaceColor,
            contentColor = contentColor,
            modifier = Modifier.size(HudButtonHeight)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    painter = painterResource(Res.drawable.ic_arrow_back),
                    contentDescription = "Back",
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Text(
            text = chapterTitle.ifBlank { "Chapter" },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp)
        )

        Surface(
            onClick = onQueueClick,
            shape = RoundedCornerShape(50),
            shadowElevation = HudElevation,
            color = surfaceColor,
            contentColor = contentColor,
            modifier = Modifier.height(HudButtonHeight)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Text(
                    text = chapterCount,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/** Vertical tab hugging a screen edge. Only the corners facing the content are rounded. */
@Composable
private fun ChapterEdgeTab(
    label: String,
    onLeftEdge: Boolean,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
) {
    val shape = if (onLeftEdge) {
        RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp)
    } else {
        RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp)
    }
    Surface(
        onClick = onClick,
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        shadowElevation = HudElevation,
        modifier = Modifier
            .width(36.dp)
            .height(220.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(vertical = 20.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.verticalText(clockwise = !onLeftEdge)
            )
        }
    }
}

@Composable
private fun ProgressBlock(
    fraction: Float,
    elapsed: Duration,
    total: Duration,
    trackColor: Color,
    timeColor: Color,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = false,
) {
    Column(modifier.fillMaxWidth()) {
        LinearProgressIndicator(
            progress = { fraction },
            color = if (isPlaying) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.primary,
            trackColor = trackColor,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(elapsed.formatTime(), style = MaterialTheme.typography.labelSmall, color = timeColor)
            val remaining = (total - elapsed).coerceAtLeast(Duration.ZERO)
            Text("-${remaining.formatTime()}", style = MaterialTheme.typography.labelSmall, color = timeColor)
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
    surfaceColor: Color,
    contentColor: Color,
    onVoiceClick: () -> Unit,
    onSpeedClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
) {
    val secondaryAlpha by animateFloatAsState(if (showSecondary) 1f else 0f, label = "secondaryAlpha")
    // Only dim the solo play button when the rest of the chrome is hidden during playback.
    val dim = if (isPlaying && !showSecondary) 0.75f else 1f

    Box(modifier = Modifier.fillMaxWidth()) {
        AnimatedVisibility(
            visible = showSecondary,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(end = 136.dp) // keeps long voice names from colliding with the play pill
        ) {
            Surface(
                onClick = onVoiceClick,
                shape = RoundedCornerShape(50),
                color = surfaceColor,
                contentColor = contentColor,
                shadowElevation = HudElevation,
                modifier = Modifier.height(HudButtonHeight)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_record_voice_order),
                        contentDescription = "Voice",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = voiceName.ifBlank { "Voice" },
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Play/pause stays put and visible; the outer pill background & shadow fade together.
        Surface(
            shape = RoundedCornerShape(50),
            color = surfaceColor.copy(alpha = secondaryAlpha * dim),
            shadowElevation = (HudElevation.value * secondaryAlpha).dp,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .height(HudButtonHeight)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(4.dp)) {
                Surface(
                    onClick = onPlayPauseClick,
                    enabled = !isSeeking,
                    shape = CircleShape,
                    color = if (isPlaying) MaterialTheme.colorScheme.primaryContainer.copy(alpha = dim) else MaterialTheme.colorScheme.primary.copy(alpha = dim),
                    contentColor = if (isPlaying) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = dim) else MaterialTheme.colorScheme.onPrimary.copy(alpha = dim),
                    shadowElevation = (HudElevation.value * (1f - secondaryAlpha)).dp,
                    modifier = Modifier.size(HudButtonHeight - 8.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        if (isSeeking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = if (isPlaying) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = dim) else MaterialTheme.colorScheme.onPrimary.copy(alpha = dim),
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
                    color = contentColor.copy(alpha = secondaryAlpha * dim),
                    modifier = Modifier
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