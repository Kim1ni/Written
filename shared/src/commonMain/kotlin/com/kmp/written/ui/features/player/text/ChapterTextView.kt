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
import androidx.compose.runtime.mutableIntStateOf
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
import com.kmp.written.ui.components.modifiers.TorchState
import com.kmp.written.ui.components.modifiers.fadingEdges
import com.kmp.written.ui.components.modifiers.onKeyboardPlayback
import com.kmp.written.ui.components.modifiers.onKeyboardScroll
import com.kmp.written.ui.components.modifiers.rememberTorchState
import com.kmp.written.ui.components.modifiers.torchLight
import com.kmp.written.ui.components.modifiers.verticalText
import com.kmp.written.ui.features.player.PlayerControlActions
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

private val ColumnMaxWidth = 720.dp // reading column and bottom controls share this width
private val HudElevation = 4.dp
private val HudButtonHeight = ButtonDefaults.MediumContainerHeight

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

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        onBackCompleted = onBackClick,
    )

    val listState = rememberLazyListState()
    val density = LocalDensity.current

    var touchCount by remember { mutableIntStateOf(0) }
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val isDragged by listState.interactionSource.collectIsDraggedAsState()
    val isScrolling = listState.isScrollInProgress
    val currentDirection by remember(currentSentenceIndex) {
        derivedStateOf { currentSentenceDirection(listState, currentSentenceIndex) }
    }

    val currentQueueIndex = remember(playerState.currentChapter, playerState.queue) {
        val chapter = playerState.currentChapter
        if (chapter != null) {
            playerState.queue.indexOfFirst { it.uid == chapter.uid }.takeIf { it != -1 } ?: chapter.index
        } else 0
    }
    val hasNextChapter = playerState.queue.getOrNull(currentQueueIndex + 1) != null

    val progressFraction = if (playerState.totalDuration > Duration.ZERO) {
        (playerState.timeElapsed / playerState.totalDuration).toFloat().coerceIn(0f, 1f)
    } else 0f
    val isChapterCompleted = playerState.isChapterCompleted || progressFraction >= 0.999f

    val readerState = rememberReaderState(
        isPlaying = isPlaying,
        isSeeking = playerState.isSeeking,
        isCompleted = isChapterCompleted,
        hasNextChapter = hasNextChapter,
        isDragged = isDragged,
        isScrolling = isScrolling,
        scrollDirection = currentDirection,
        isHovered = isHovered,
        touchCount = touchCount,
    )

    val torch = rememberTorchState(
        isRoomDark = readerState.isRoomDark,
        isBulbFlickering = readerState.isBulbFlickering,
    ) {
        torchTargetY(listState, currentSentenceIndex, density)
    }

    val roomMix = (torch.room * 0.9f).coerceIn(0f, 1f)
    val hudSurfaceColor = lerp(MaterialTheme.colorScheme.surfaceContainerHigh, TorchHudSurface, roomMix)
    val hudContentColor = lerp(MaterialTheme.colorScheme.onSurface, TorchHudContent, roomMix)
    val hudTimeColor = lerp(MaterialTheme.colorScheme.onSurfaceVariant, TorchHudContent.copy(alpha = 0.72f), roomMix)
    val hudTrackColor = lerp(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f), Color.White.copy(alpha = 0.18f), torch.room)
    val tabSurfaceColor = lerp(MaterialTheme.colorScheme.secondaryContainer, TorchTabSurface, roomMix)
    val tabContentColor = lerp(MaterialTheme.colorScheme.onSecondaryContainer, TorchTabContent, roomMix)

    val chromeAlpha by animateFloatAsState(
        targetValue = if (readerState.showChrome) 1f else 0f,
        label = "chromeAlpha",
    )

    val progressAlpha by animateFloatAsState(
        targetValue = readerState.progressAlphaTarget,
        label = "progressAlpha",
    )

    val palette = ReaderPalette(
        hudSurfaceColor = hudSurfaceColor,
        hudContentColor = hudContentColor,
        hudTimeColor = hudTimeColor,
        hudTrackColor = hudTrackColor,
        tabSurfaceColor = tabSurfaceColor,
        tabContentColor = tabContentColor,
        chromeAlpha = chromeAlpha,
        progressAlpha = progressAlpha,
    )

    // Follow the current sentence unless the state machine is in detached mode.
    LaunchedEffect(currentSentenceIndex, readerState.isAutoScrollDetached) {
        if (!readerState.isAutoScrollDetached && currentSentenceIndex in sentences.indices) {
            val offsetPx = with(density) { -160.dp.roundToPx() }
            listState.animateScrollToItemExpressive(currentSentenceIndex, offsetPx)
        }
    }

    ChapterTextContent(
        playerState = playerState,
        playerControlActions = playerControlActions,
        readerState = readerState,
        torch = torch,
        palette = palette,
        listState = listState,
        density = density,
        interactionSource = interactionSource,
        currentQueueIndex = currentQueueIndex,
        progressFraction = progressFraction,
        onTouch = { touchCount++ },
        onSentenceClick = { index ->
            readerState.onReattachSentence()
            onSentenceClick(index)
        },
        onSpeedClick = onSpeedClick,
        onVoiceClick = onVoiceClick,
        onQueueClick = onQueueClick,
        onBackClick = onBackClick,
        modifier = modifier,
    )
}

@Composable
fun ChapterTextContent(
    playerState: ChapterPlayerState,
    playerControlActions: PlayerControlActions,
    readerState: ReaderRoomStateMachine,
    torch: TorchState,
    palette: ReaderPalette,
    listState: LazyListState,
    density: Density,
    interactionSource: MutableInteractionSource,
    currentQueueIndex: Int,
    progressFraction: Float,
    onTouch: () -> Unit,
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
    val showChrome = readerState.showChrome

    Box(
        modifier = modifier
            .fillMaxSize()
            .hoverable(interactionSource)
            .onKeyboardPlayback(isPlaying, playerControlActions)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    onTouch()
                }
            },
    ) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {}

        // The dark room covers the whole window. The torch is mounted at the reading
        // column's left edge, so its light spills outward instead of stopping at a seam.
        val columnMaxWidthPx = with(density) { ColumnMaxWidth.toPx() }
        Box(
            Modifier
                .fillMaxSize()
                .torchLight(torch) { width -> ((width - columnMaxWidthPx) / 2f).coerceAtLeast(0f) },
        ) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(top = 100.dp, bottom = 180.dp, start = 56.dp, end = 56.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = ColumnMaxWidth)
                    .align(Alignment.Center)
                    .fadingEdges(scrollableState = listState, orientation = Orientation.Vertical, length = 120.dp)
                    .onKeyboardScroll(listState, Orientation.Vertical),
            ) {
                itemsIndexed(sentences) { index, text ->
                    SentenceItem(
                        text = text,
                        isCurrent = index == currentSentenceIndex,
                        isPast = index < currentSentenceIndex,
                        isPlaying = isPlaying,
                        onClick = { onSentenceClick(index) },
                    )
                }
            }
        }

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
                surfaceColor = palette.hudSurfaceColor,
                contentColor = palette.hudContentColor,
                onBackClick = onBackClick,
                onQueueClick = onQueueClick,
            )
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
                containerColor = palette.tabSurfaceColor,
                contentColor = palette.tabContentColor,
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
                containerColor = palette.tabSurfaceColor,
                contentColor = palette.tabContentColor,
                onClick = playerControlActions.onNext,
            )
        }

        // Shown only after the user scrolls away from the current sentence
        AnimatedVisibility(
            visible = readerState.showReturnPill && readerState.scrollDirection != 0,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 150.dp),
        ) {
            Surface(
                onClick = { readerState.onReattachSentence() },
                shape = RoundedCornerShape(50),
                color = palette.hudSurfaceColor,
                contentColor = palette.hudContentColor,
                shadowElevation = HudElevation,
                modifier = Modifier.height(HudButtonHeight),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp),
                ) {
                    val isAbove = readerState.scrollDirection < 0
                    Icon(
                        painter = painterResource(
                            if (isAbove) Res.drawable.ic_arrow_upward else Res.drawable.ic_arrow_downward,
                        ),
                        contentDescription = if (isAbove) "Current sentence above" else "Current sentence below",
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Current sentence",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        // Bottom: progress dims independently; play/pause remains accessible during playback.
        Column(
            modifier = Modifier
                .widthIn(max = ColumnMaxWidth)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .align(Alignment.BottomCenter),
        ) {
            ProgressBlock(
                fraction = progressFraction,
                elapsed = playerState.timeElapsed,
                total = playerState.totalDuration,
                trackColor = palette.hudTrackColor,
                timeColor = palette.hudTimeColor,
                isPlaying = isPlaying,
                modifier = Modifier.alpha(palette.progressAlpha),
            )
            Spacer(Modifier.height(12.dp))
            ControlsRow(
                voiceName = playerState.playbackVoice?.name.orEmpty(),
                speedText = "${playerState.playbackSpeed.toCleanString()}x",
                isPlaying = isPlaying,
                isSeeking = playerState.isSeeking,
                showSecondary = showChrome,
                surfaceColor = palette.hudSurfaceColor,
                contentColor = palette.hudContentColor,
                onVoiceClick = onVoiceClick,
                onSpeedClick = onSpeedClick,
                onPlayPauseClick = {
                    if (isPlaying) playerControlActions.onPausePress() else playerControlActions.onPlayPress()
                },
            )
        }

        if (readerState.showEndCountdown && nextChapter != null) {
            ChapterEndCountdownOverlay(
                finishedChapterTitle = playerState.currentChapter?.title.orEmpty(),
                currentChapterIndex = currentQueueIndex,
                totalChapters = totalChapters,
                nextChapterTitle = nextChapter.title.ifBlank { "Chapter ${currentQueueIndex + 2}" },
                nextChapterSubtitle = nextChapter.bookName,
                onStartNext = {
                    readerState.onDismissCountdown()
                    playerControlActions.onNext()
                },
                onStopHere = {
                    readerState.onDismissCountdown()
                    playerControlActions.onPausePress()
                },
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
    val emphasized = isPlaying && isCurrent
    val dimmed = isPlaying && !isCurrent
    val motionScheme = MaterialTheme.motionScheme

    val dimmingTransition = updateTransition(
        targetState = dimmed,
        label = "dimmingTransition",
    )

    val dimmedAlphaTarget = if (isPast) 0.45f else 0.85f

    val alpha by dimmingTransition.animateFloat(
        transitionSpec = { motionScheme.defaultEffectsSpec() },
        label = "sentenceAlpha",
    ) { isDimmed ->
        if (isDimmed) dimmedAlphaTarget else 1f
    }
    val scale by dimmingTransition.animateFloat(
        transitionSpec = { motionScheme.defaultSpatialSpec() },
        label = "sentenceScale",
    ) { isDimmed ->
        if (isDimmed) 0.92f else 1f
    }
    val color by dimmingTransition.animateColor(
        transitionSpec = { motionScheme.defaultEffectsSpec() },
        label = "sentenceColor",
    ) { isDimmed ->
        if (isDimmed) MaterialTheme.colorScheme.onSurfaceVariant
        else MaterialTheme.colorScheme.onBackground
    }

    val markerAlpha by animateFloatAsState(
        targetValue = if (!isPlaying && isCurrent) 1f else 0f,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "sentenceMarker",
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
            .padding(vertical = 4.dp),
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
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            onClick = onBackClick,
            shape = CircleShape,
            shadowElevation = HudElevation,
            color = surfaceColor,
            contentColor = contentColor,
            modifier = Modifier.size(HudButtonHeight),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    painter = painterResource(Res.drawable.ic_arrow_back),
                    contentDescription = "Back",
                    modifier = Modifier.size(20.dp),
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
                .padding(horizontal = 16.dp),
        )

        Surface(
            onClick = onQueueClick,
            shape = RoundedCornerShape(50),
            shadowElevation = HudElevation,
            color = surfaceColor,
            contentColor = contentColor,
            modifier = Modifier.height(HudButtonHeight),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 16.dp),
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
            .height(220.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(vertical = 20.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.verticalText(clockwise = !onLeftEdge),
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
            horizontalArrangement = Arrangement.SpaceBetween,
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
    val dim = if (isPlaying && !showSecondary) 0.75f else 1f

    Box(modifier = Modifier.fillMaxWidth()) {
        AnimatedVisibility(
            visible = showSecondary,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(end = 136.dp),
        ) {
            Surface(
                onClick = onVoiceClick,
                shape = RoundedCornerShape(50),
                color = surfaceColor,
                contentColor = contentColor,
                shadowElevation = HudElevation,
                modifier = Modifier.height(HudButtonHeight),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_record_voice_order),
                        contentDescription = "Voice",
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = voiceName.ifBlank { "Voice" },
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = surfaceColor.copy(alpha = secondaryAlpha * dim),
            shadowElevation = (HudElevation.value * secondaryAlpha).dp,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .height(HudButtonHeight),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(4.dp)) {
                Surface(
                    onClick = onPlayPauseClick,
                    enabled = !isSeeking,
                    shape = CircleShape,
                    color = if (isPlaying) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = dim)
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = dim)
                    },
                    contentColor = if (isPlaying) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = dim)
                    } else {
                        MaterialTheme.colorScheme.onPrimary.copy(alpha = dim)
                    },
                    shadowElevation = (HudElevation.value * (1f - secondaryAlpha)).dp,
                    modifier = Modifier.size(HudButtonHeight - 8.dp),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        if (isSeeking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = if (isPlaying) {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = dim)
                                } else {
                                    MaterialTheme.colorScheme.onPrimary.copy(alpha = dim)
                                },
                                strokeWidth = 2.5.dp,
                            )
                        } else {
                            Icon(
                                painter = painterResource(if (isPlaying) Res.drawable.ic_pause else Res.drawable.ic_play),
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }
                Text(
                    text = speedText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = contentColor.copy(alpha = secondaryAlpha * dim),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(enabled = showSecondary, onClick = onSpeedClick)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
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