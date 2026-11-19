package com.kmp.written.ui.features.book_details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.ChapterInfo
import com.kmp.written.domain.models.ChapterInfoId
import com.kmp.written.ui.theme.AppTheme
import org.jetbrains.compose.resources.painterResource
import written.shared.generated.resources.Res
import written.shared.generated.resources.ic_bookmark_filled
import written.shared.generated.resources.ic_bookmark_outlined
import written.shared.generated.resources.ic_done
import written.shared.generated.resources.ic_play
import kotlin.time.Duration.Companion.minutes

@Composable
fun ChapterListItem(
    chapter: ChapterInfo,
    onClick: () -> Unit,
    onBookmarkToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 16.dp,
                    vertical = 4.dp
                )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = chapter.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                IconButton(onClick = onBookmarkToggle) {
                    Icon(
                        painter = painterResource(
                            if (chapter.isBookmarked) Res.drawable.ic_bookmark_filled else Res.drawable.ic_bookmark_outlined
                        ),
                        contentDescription = if (chapter.isBookmarked) "Remove bookmark" else "Add bookmark",
                        tint = if (chapter.isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            if (chapter.summary.isNotBlank()) {
                Text(
                    text = chapter.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Thin,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (chapter.readFinished()) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_done),
                                contentDescription = chapter.formattedRemainingDurationText,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = chapter.formattedRemainingDurationText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (chapter.readStarted()) {

                        LinearProgressIndicator(
                            progress = { chapter.progress },
                            modifier = Modifier.width(64.dp)
                        )
                    }
                }

                IconButton(onClick = onClick) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_play),
                        contentDescription = "Play chapter",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun ChapterListItemPreview() {
    val sampleChapter = ChapterInfo(
        id = ChapterInfoId("ch-1"),
        bookInfoId = BookInfoId("bk-1"),
        sourceStartPage = 1,
        sourceEndPage = 25,
        depth = 0,
        index = 0,
        title = "Chapter 1: The Reaping",
        summary = "Mr. and Mrs. Dursley, of number four, Privet Drive, were proud to say that they were perfectly normal, thank you very much. They were the last people you’d expect to be involved in anything strange or mysterious, because they just didn’t hold with such nonsense.",
        content = "",
        lastPlayedSentenceIndex = 12,
        playedDuration = 5.minutes,
        totalDuration = 28.minutes,
        isBookmarked = true
    )

    AppTheme {
        Surface {
            ChapterListItem(
                chapter = sampleChapter,
                onClick = {},
                onBookmarkToggle = {}
            )
        }
    }
}
