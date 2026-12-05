package com.kmp.written.ui.features.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalGridApi
import androidx.compose.foundation.layout.Grid
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.kmp.written.domain.player.models.ChapterPlayerState
import com.kmp.written.domain.player.models.PlayerChapter
import com.kmp.written.ui.components.BookImage
import com.kmp.written.ui.components.Loading
import com.kmp.written.ui.components.models.ActionItem
import com.kmp.written.ui.components.models.DevicePreviews
import com.kmp.written.ui.components.models.PreviewUtil
import com.kmp.written.ui.components.modifiers.fadingEdges
import com.kmp.written.ui.components.modifiers.onKeyboardPlayback
import com.kmp.written.ui.features.player.queue.QueuePaneContent
import com.kmp.written.ui.features.player.text.ChapterTextView
import com.kmp.written.ui.features.player.voice.VoiceSelectionPaneContent
import com.kmp.written.ui.theme.AppTheme
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.viewmodel.koinViewModel
import written.shared.generated.resources.Res
import written.shared.generated.resources.ic_arrow_back
import written.shared.generated.resources.ic_bookmark_filled
import written.shared.generated.resources.ic_bookmark_outlined
import written.shared.generated.resources.ic_forward_30
import written.shared.generated.resources.ic_list
import written.shared.generated.resources.ic_menu_open
import written.shared.generated.resources.ic_more_vert
import written.shared.generated.resources.ic_pause
import written.shared.generated.resources.ic_play
import written.shared.generated.resources.ic_record_voice_order
import written.shared.generated.resources.ic_replay_30
import written.shared.generated.resources.ic_skip_next
import written.shared.generated.resources.ic_skip_previous
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@Composable
fun PlayerScreen(
    onBackClick: () -> Unit,
    onOpenQueueClick: () -> Unit,
    onOpenVoiceClick: () -> Unit,
    onCoverClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlayerViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var isTextViewMode by remember { mutableStateOf(false) }

    val playerControlActions = remember(viewModel) {
        PlayerControlActions(
            onPlayPress = viewModel::onPlay,
            onPausePress = viewModel::onPause,
            onAdvanceBy = viewModel::onAdvanceBy,
            onRewindBy = viewModel::onRewindBy,
            onSeekingStarted = viewModel::onSeekingStarted,
            onSeekingFinished = viewModel::onSeekingFinished,
            onNext = viewModel::onNext,
            onPrevious = viewModel::onPrevious,
        )
    }

    when {
        uiState.playingChapter == null -> {
            Loading(
                texts = listOf(
                    "Loading player...",
                    "Connecting audio engine...",
                    "Preparing chapter...",
                    "Almost ready..."
                )
            )
        }
        else -> {
            AnimatedContent(
                targetState = isTextViewMode,
                label = "PlayerModeAnimation"
            ) { showTextView ->
                if (showTextView) {
                    ChapterTextView(
                        playerState = uiState.playerState,
                        playerControlActions = playerControlActions,
                        onSentenceClick = viewModel::seekToSentence,
                        onSpeedClick = viewModel::toggleSpeed,
                        onVoiceClick = onOpenVoiceClick,
                        onQueueClick = onOpenQueueClick,
                        onBackClick = { isTextViewMode = false },
                        modifier = modifier.then(
                            if (uiState.isPlaying) Modifier.keepScreenOn()
                            else Modifier
                        )
                    )
                } else {
                    PlayerScreenContent(
                        uiState = uiState,
                        playerControlActions = playerControlActions,
                        onBookmarkToggle = {
                            uiState.chapter?.let { chapter ->
                                viewModel.toggleBookmark(chapter.id)
                            }
                        },
                        onOpenQueueClick = onOpenQueueClick,
                        onOpenVoiceClick = onOpenVoiceClick,
                        onOpenTextViewClick = { isTextViewMode = true },
                        onCoverClick = onCoverClick,
                        onBackClick = onBackClick,
                        modifier = modifier
                    )
                }
            }
        }
    }
}

@Composable
fun PlayerQueueScreen(
    onCloseClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlayerViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    QueuePaneContent(
        queue = uiState.queue,
        currentChapterUid = uiState.playingChapter?.uid?.value,
        onChapterSelect = { chapter ->
            viewModel.chapterPlayer.play(chapter)
        },
        onCloseClick = onCloseClick,
        modifier = modifier
    )
}

@Composable
fun VoiceSelectionScreen(
    onCloseClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlayerViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    VoiceSelectionPaneContent(
        voices = uiState.voices,
        selectedVoice = uiState.selectedVoice,
        onVoiceSelect = viewModel::selectVoice,
        onVoiceDownload = viewModel::downloadVoice,
        onCancelDownload = viewModel::cancelVoiceDownload,
        onCloseClick = onCloseClick,
        modifier = modifier
    )
}

@OptIn(ExperimentalGridApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreenContent(
    uiState: PlayerUiState,
    playerControlActions: PlayerControlActions,
    onBookmarkToggle: () -> Unit,
    onOpenQueueClick: () -> Unit,
    onOpenVoiceClick: () -> Unit,
    onOpenTextViewClick: () -> Unit,
    onCoverClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        try {
            focusRequester.requestFocus()
        } catch (_: Exception) {
        }
    }

    val chapter = uiState.playingChapter!!
    val chapterIsBookmarked = uiState.chapter?.isBookmarked

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Now playing",
                        style = MaterialTheme.typography.titleMedium,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_arrow_back),
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                actions = {
                    Box {
                        var showMenu by remember { mutableStateOf(false) }
                        IconButton(onClick = { showMenu = true }) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_more_vert),
                                contentDescription = "More Options",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            offset = DpOffset(0.dp, 8.dp)
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (chapterIsBookmarked == true) "Remove Bookmark" else "Bookmark Chapter"
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    onBookmarkToggle()
                                },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(
                                            if (chapterIsBookmarked == true) Res.drawable.ic_bookmark_filled
                                            else Res.drawable.ic_bookmark_outlined
                                        ),
                                        contentDescription = null
                                    )
                                }
                            )
                        }
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .onKeyboardPlayback(uiState.isPlaying, playerControlActions)
    ) { innerPadding ->
        val canPrevious = uiState.currentChapterIndex > 0 || uiState.timeElapsed > 3.seconds
        val canNext = uiState.currentChapterIndex < uiState.totalChaptersCount - 1
        val maxContentWidth = 824.dp
        var isCompact = true

        Grid(
            config = {
                isCompact = constraints.maxWidth.toDp() < 600.dp
                if (isCompact) {
                    compactPlayerGridConfig()
                } else {
                    mediumAndDesktopPlayerGridConfig()
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp)
                .padding(top = 16.dp, bottom = 24.dp)
        ) {
            // 1. Cover
            PlayerCover(
                coverPath = chapter.bookCoverFilePath,
                title = chapter.title,
                onCoverClick = onCoverClick,
                modifier = Modifier.gridItem(PlayerArea.Cover, Alignment.Center)
            )

            // 2. Meta
            PlayerMetadataSection(
                title = chapter.title,
                bookName = chapter.bookName,
                authors = chapter.bookAuthors,
                isPlaying = uiState.isPlaying,
                modifier = Modifier.gridItem(
                    areaId = PlayerArea.Meta,
                    alignment = (if (isCompact) Alignment.Center else Alignment.Start) as Alignment
                )
            )

            // 3. Actions
            PlayerActionRow(
                currentChapterIndex = uiState.currentChapterIndex,
                totalChaptersCount = uiState.totalChaptersCount,
                selectedVoiceName = uiState.selectedVoice?.name,
                onOpenQueueClick = onOpenQueueClick,
                onOpenVoiceClick = onOpenVoiceClick,
                onOpenTextViewClick = onOpenTextViewClick,
                modifier = Modifier.gridItem(
                    areaId = PlayerArea.Actions,
                    alignment = (if (isCompact) Alignment.Center else Alignment.Start) as Alignment
                )
            )

            // 4. Progress
            PlayerProgressSection(
                progressFraction = uiState.progressFraction,
                timeElapsed = uiState.timeElapsed,
                totalDuration = uiState.totalDuration,
                onSeekingStarted = playerControlActions.onSeekingStarted,
                onSeekingFinished = playerControlActions.onSeekingFinished,
                modifier = Modifier
                    .gridItem(PlayerArea.Progress, Alignment.Center)
                    .widthIn(max = maxContentWidth)
            )

            // 5. Controls
            PlayerControlButtons(
                isPlaying = uiState.isPlaying,
                isSeeking = uiState.isSeeking,
                canPrevious = canPrevious,
                canNext = canNext,
                playerControlActions = playerControlActions,
                focusRequester = focusRequester,
                modifier = Modifier
                    .gridItem(PlayerArea.Controls, Alignment.Center)
                    .widthIn(max = 412.dp)
            )
        }
    }
}

@Composable
fun PlayerCover(
    coverPath: String?,
    title: String,
    onCoverClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            onClick = onCoverClick,
            shape = RoundedCornerShape(16.dp),
            shadowElevation = 8.dp,
            modifier = Modifier
                .widthIn(max = 280.dp)
                .heightIn(max = 360.dp)
                .fillMaxWidth(0.75f)
                .fillMaxHeight(0.75f)
                .aspectRatio(0.6188f)
        ) {
            BookImage(
                coverPath = coverPath,
                contentDescription = title,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun PlayerMetadataSection(
    title: String,
    bookName: String,
    authors: List<String>,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val fadeLength = 16.dp
        Box(
            modifier = Modifier
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawWithContent {
                    drawContent()
                    val fadePx = fadeLength.toPx()

                    val edgeFadeBrush = Brush.horizontalGradient(
                        0.0f to Color.Transparent,
                        fadePx / size.width to Color.Black,
                        (size.width - fadePx) / size.width to Color.Black,
                        1.0f to Color.Transparent
                    )

                    drawRect(
                        brush = edgeFadeBrush,
                        blendMode = BlendMode.DstIn
                    )
                }
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                softWrap = false,
                maxLines = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .basicMarquee(
                        iterations = if (isPlaying) Int.MAX_VALUE else 0,
                        repeatDelayMillis = 0,
                        initialDelayMillis = 0,
                        spacing = MarqueeSpacing(32.dp),
                        velocity = 40.dp
                    )
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = bookName,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        val authorsText = authors.joinToString(", ")
        if (authorsText.isNotBlank()) {
            Text(
                text = "by $authorsText",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PlayerActionRow(
    currentChapterIndex: Int,
    totalChaptersCount: Int,
    selectedVoiceName: String?,
    onOpenQueueClick: () -> Unit,
    onOpenVoiceClick: () -> Unit,
    onOpenTextViewClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val actionItems = remember(
        currentChapterIndex,
        totalChaptersCount,
        selectedVoiceName
    ) {
        listOf(
            ActionItem(
                icon = Res.drawable.ic_list,
                label = "${currentChapterIndex + 1} of $totalChaptersCount Chapters",
                action = onOpenQueueClick
            ),
            ActionItem(
                icon = Res.drawable.ic_record_voice_order,
                label = selectedVoiceName ?: "Voices",
                action = onOpenVoiceClick
            ),
            ActionItem(
                icon = Res.drawable.ic_menu_open,
                label = "Text View",
                action = onOpenTextViewClick
            )
        )
    }

    val actionLazyListState = rememberLazyListState()

    LazyRow(
        state = actionLazyListState,
        horizontalArrangement = Arrangement.spacedBy(
            12.dp,
            Alignment.CenterHorizontally
        ),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .fadingEdges(
                scrollableState = actionLazyListState,
                orientation = Orientation.Horizontal
            )
            .focusGroup()
    ) {
        items(actionItems, key = { it.label }) { item ->
            Surface(
                onClick = item.action,
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(
                        horizontal = 16.dp,
                        vertical = 10.dp
                    )
                ) {
                    Icon(
                        painter = painterResource(item.icon),
                        contentDescription = item.label,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun PlayerProgressSection(
    progressFraction: Float,
    timeElapsed: Duration,
    totalDuration: Duration,
    onSeekingStarted: () -> Unit,
    onSeekingFinished: (Duration) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth().focusGroup()) {
        var sliderPosition by remember(progressFraction) {
            mutableStateOf<Float?>(null)
        }
        val currentFraction = sliderPosition ?: progressFraction

        Slider(
            value = currentFraction,
            onValueChange = {
                sliderPosition = it
                onSeekingStarted()
            },
            onValueChangeFinished = {
                sliderPosition?.let { fraction ->
                    val totalMs = totalDuration.inWholeMilliseconds
                    if (totalMs > 0) {
                        val targetMs = (totalMs * fraction.coerceIn(0f, 1f)).toLong()
                        onSeekingFinished(targetMs.milliseconds)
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

            val remaining = totalDuration - timeElapsed
            Text(
                text = "-${remaining.formatTime()}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun PlayerControlButtons(
    isPlaying: Boolean,
    isSeeking: Boolean,
    canPrevious: Boolean,
    canNext: Boolean,
    playerControlActions: PlayerControlActions,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null
) {
    Row(
        modifier = modifier.fillMaxWidth().focusGroup(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = playerControlActions.onPrevious,
            enabled = canPrevious
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_skip_previous),
                contentDescription = "Previous Chapter",
                tint = if (canPrevious) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.38f),
                modifier = Modifier.size(28.dp)
            )
        }

        IconButton(onClick = { playerControlActions.onRewindBy(10.seconds) }) {
            Icon(
                painter = painterResource(Res.drawable.ic_replay_30),
                contentDescription = "Rewind 10s",
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(28.dp)
            )
        }

        // Play / Pause Button
        Surface(
            onClick = {
                if (isPlaying) {
                    playerControlActions.onPausePress()
                } else {
                    playerControlActions.onPlayPress()
                }
            },
            enabled = !isSeeking,
            shape = CircleShape,
            color = if (isPlaying) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.primary,
            contentColor = if (isPlaying) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onPrimary,
            shadowElevation = 4.dp,
            modifier = Modifier
                .size(64.dp)
                .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                if (isSeeking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(32.dp),
                        color = if (isPlaying) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 3.dp
                    )
                } else {
                    Icon(
                        painter = painterResource(
                            if (isPlaying) Res.drawable.ic_pause else Res.drawable.ic_play
                        ),
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }

        IconButton(onClick = { playerControlActions.onAdvanceBy(10.seconds) }) {
            Icon(
                painter = painterResource(Res.drawable.ic_forward_30),
                contentDescription = "Forward 10s",
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(28.dp)
            )
        }

        IconButton(
            onClick = playerControlActions.onNext,
            enabled = canNext
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_skip_next),
                contentDescription = "Next Chapter",
                tint = if (canNext) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.38f),
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

private fun Duration.formatTime(): String {
    val remainingHours= inWholeHours % 60
    val remainingMinutes = inWholeMinutes % 60
    val remainingSeconds = inWholeSeconds % 60

    return if (remainingHours > 0) {
        "${remainingHours}:${remainingMinutes.toString().padStart(2, '0')}:${remainingSeconds.toString().padStart(2, '0')}"
    } else {
        "${remainingMinutes}:${remainingSeconds.toString().padStart(2, '0')}"
    }
}

@DevicePreviews
@Composable
private fun PlayerScreenContentPreview() {
    AppTheme {
        PlayerScreenContent(
            uiState = PlayerUiState(
                chapter = PreviewUtil.sampleChapters.firstOrNull(),
            ),
            playerControlActions = PlayerControlActions(
                onPlayPress = {},
                onPausePress = {},
                onAdvanceBy = {},
                onRewindBy = {},
                onSeekingStarted = {},
                onSeekingFinished = {},
                onNext = {},
                onPrevious = {}
            ),
            onBookmarkToggle = {},
            onBackClick = {},
            onOpenQueueClick = {},
            onOpenVoiceClick = {},
            onOpenTextViewClick = {},
            onCoverClick = {},
        )
    }
}
