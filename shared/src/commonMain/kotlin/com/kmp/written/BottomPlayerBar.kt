package com.kmp.written

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kmp.written.domain.player.models.PlayerChapter
import com.kmp.written.ui.components.BookImage
import com.kmp.written.ui.components.models.PreviewUtil
import com.kmp.written.ui.components.modifiers.onKeyboardPlayback
import com.kmp.written.ui.features.player.PlayerControlActions
import com.kmp.written.ui.theme.AppTheme
import org.jetbrains.compose.resources.painterResource
import written.shared.generated.resources.Res
import written.shared.generated.resources.ic_forward_30
import written.shared.generated.resources.ic_pause
import written.shared.generated.resources.ic_play
import written.shared.generated.resources.ic_replay_30
import written.shared.generated.resources.ic_skip_next
import written.shared.generated.resources.ic_skip_previous
import kotlin.time.Duration

@Composable
fun BottomPlayerBar(
    chapter: PlayerChapter,
    isPlaying: Boolean,
    isSeeking: Boolean = false,
    onPlayPauseClick: () -> Unit,
    onRewindClick: () -> Unit,
    onBarClick: () -> Unit,
    modifier: Modifier = Modifier,
    onCoverClick: (() -> Unit)? = null,
    windowInsets: WindowInsets = WindowInsets(0),
    onForwardClick: (() -> Unit)? = null,
    onPreviousClick: (() -> Unit)? = null,
    onNextClick: (() -> Unit)? = null,
) {
    val playerControlActions = remember(onPlayPauseClick, onRewindClick, onNextClick, onPreviousClick, onForwardClick) {
        PlayerControlActions(
            onPlayPress = onPlayPauseClick,
            onPausePress = onPlayPauseClick,
            onAdvanceBy = { onForwardClick?.invoke() },
            onRewindBy = { onRewindClick() },
            onNext = { onNextClick?.invoke() },
            onPrevious = { onPreviousClick?.invoke() },
            onSeekingStarted = {},
            onSeekingFinished = {}
        )
    }

    val duration = chapter.duration
    val progressFraction = if (duration != null && duration > Duration.ZERO) {
        (chapter.playedDuration / duration).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }

    Surface(
        onClick = onBarClick,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(windowInsets)
            .onKeyboardPlayback(isPlaying, playerControlActions)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                val isCompact = maxWidth < 500.dp

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BookImage(
                        coverPath = chapter.bookCoverFilePath,
                        contentDescription = chapter.bookName,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .then(
                                if (onCoverClick != null) {
                                    Modifier.clickable(onClick = onCoverClick)
                                } else Modifier
                            )
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = chapter.title.ifEmpty { "Chapter 1" },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = chapter.bookName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Adaptive Controls
                    if (!isCompact && onPreviousClick != null) {
                        IconButton(onClick = onPreviousClick) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_skip_previous),
                                contentDescription = "Previous Chapter",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    IconButton(onClick = onRewindClick) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_replay_30),
                            contentDescription = "Rewind 10 seconds",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    // Play / Pause Pill Surface
                    Surface(
                        onClick = onPlayPauseClick,
                        enabled = !isSeeking,
                        shape = CircleShape,
                        color = if (isPlaying) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.primary,
                        contentColor = if (isPlaying) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (isSeeking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = if (isPlaying) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onPrimary,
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

                    if (!isCompact) {
                        Spacer(modifier = Modifier.width(4.dp))

                        IconButton(onClick = { onForwardClick?.invoke() }) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_forward_30),
                                contentDescription = "Forward 10 seconds",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    if (!isCompact && onNextClick != null) {
                        IconButton(onClick = onNextClick) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_skip_next),
                                contentDescription = "Next Chapter",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            // Thin progress bar along the bottom edge
            if (progressFraction > 0f) {
                LinearProgressIndicator(
                    progress = { progressFraction },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                )
            }
        }
    }
}

@Preview
@Composable
private fun BottomPlayerBarPreview() {
    AppTheme {
        Surface {
            BottomPlayerBar(
                chapter = PlayerChapter(PreviewUtil.sampleBook1, PreviewUtil.sampleChapters.first()),
                isPlaying = true,
                onPlayPauseClick = {},
                onRewindClick = {},
                onBarClick = {},
                modifier = Modifier.padding(8.dp)
            )
        }
    }
}
