package com.kmp.written

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.kmp.written.ui.features.player.PlayerControlActions
import com.kmp.written.ui.components.modifiers.onKeyboardPlayback
import com.kmp.written.ui.theme.AppTheme
import org.jetbrains.compose.resources.painterResource
import written.shared.generated.resources.Res
import written.shared.generated.resources.ic_pause
import written.shared.generated.resources.ic_play
import written.shared.generated.resources.ic_replay_30

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding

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
    onNextClick: (() -> Unit)? = null
) {
    val playerControlActions = remember(onPlayPauseClick, onRewindClick, onNextClick) {
        PlayerControlActions(
            onPlayPress = onPlayPauseClick,
            onPausePress = onPlayPauseClick,
            onAdvanceBy = {},
            onRewindBy = { onRewindClick() },
            onNext = { onNextClick?.invoke() },
            onPrevious = {},
            onSeekingStarted = {},
            onSeekingFinished = {}
        )
    }

    Surface(
        onClick = onBarClick,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(windowInsets)
            .onKeyboardPlayback(isPlaying, playerControlActions)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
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

            IconButton(onClick = onRewindClick) {
                Icon(
                    painter = painterResource(Res.drawable.ic_replay_30),
                    contentDescription = "Rewind 10 seconds",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp)
                )
            }

            IconButton(onClick = onPlayPauseClick) {
                if (isSeeking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Icon(
                        painter = painterResource(if (isPlaying) Res.drawable.ic_pause else Res.drawable.ic_play),
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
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
