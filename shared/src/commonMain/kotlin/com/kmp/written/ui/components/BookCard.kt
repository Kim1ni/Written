package com.kmp.written.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.style.ExperimentalFoundationStyleApi
import androidx.compose.foundation.style.Style
import androidx.compose.foundation.style.animate
import androidx.compose.foundation.style.border
import androidx.compose.foundation.style.focused
import androidx.compose.foundation.style.hovered
import androidx.compose.foundation.style.rememberUpdatedStyleState
import androidx.compose.foundation.style.scale
import androidx.compose.foundation.style.styleable
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.kmp.written.domain.models.BookInfo
import com.kmp.written.ui.components.models.PreviewUtil
import com.kmp.written.ui.theme.AppTheme

private const val BookCardAspectRatio = 9 / 16f

/**
 * Shared shell for the cover-style cards (grid + recent).
 * Handles interaction state, focus ring, scale, z-order and the cover gradient,
 * so the two public cards only describe what differs.
 */
@OptIn(ExperimentalFoundationStyleApi::class)
@Composable
private fun BookCoverCard(
    book: BookInfo,
    onClick: () -> Unit,
    shape: RoundedCornerShape,
    containerColor: Color,
    gradientColors: List<Color>,
    contentPadding: Dp,
    interactionScale: Float,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val styleState = rememberUpdatedStyleState(interactionSource)

    val isHovered by interactionSource.collectIsHoveredAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()

    val borderColor = MaterialTheme.colorScheme.primary
    val style = remember(borderColor, shape, interactionScale) {
        Style {
            hovered {
                animate { scale(interactionScale) }
            }
            focused {
                animate {
                    scale(interactionScale)
                    shape(shape)
                    border(2.dp, borderColor)
                }
            }
        }
    }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = shape,
        color = containerColor,
        modifier = modifier
            // Scaled card must draw above its neighbours.
            .zIndex(if (isHovered || isFocused) 1f else 0f)
            .styleable(styleState, style)
            .aspectRatio(BookCardAspectRatio)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            ImageBackgroundWithVerticalGradient(
                imagePath = book.coverFilePath,
                colors = gradientColors,
                modifier = Modifier.fillMaxSize()
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding),
                verticalArrangement = Arrangement.Bottom,
                content = content
            )
        }
    }
}

@Composable
private fun BookTitleAndAuthors(
    book: BookInfo,
    authorNames: String,
    authorStyle: androidx.compose.ui.text.TextStyle,
    authorSpacing: Dp
) {
    Text(
        text = book.title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = Color.White,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
    if (authorNames.isNotEmpty()) {
        Spacer(modifier = Modifier.height(authorSpacing))
        Text(
            text = authorNames,
            style = authorStyle,
            color = Color.White.copy(alpha = 0.8f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun BookGridCard(
    book: BookInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val authorNames = remember(book.authors) { book.authors.joinToString(", ") { it.name } }

    BookCoverCard(
        book = book,
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        gradientColors = listOf(
            Color.Black.copy(alpha = 0.15f),
            Color.Black.copy(alpha = 0.50f),
            Color.Black.copy(alpha = 0.85f)
        ),
        contentPadding = 12.dp,
        interactionScale = 1.05f,
        modifier = modifier
    ) {
        BookTitleAndAuthors(
            book = book,
            authorNames = authorNames,
            authorStyle = MaterialTheme.typography.labelSmall,
            authorSpacing = 4.dp
        )
    }
}

@Composable
fun RecentBookCard(
    book: BookInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val authorNames = remember(book.authors) { book.authors.joinToString(", ") { it.name } }
    val lastChapter = book.lastPlayedChapter

    BookCoverCard(
        book = book,
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        gradientColors = listOf(
            Color.Black.copy(alpha = 0.10f),
            Color.Black.copy(alpha = 0.55f),
            Color.Black.copy(alpha = 0.90f)
        ),
        contentPadding = 16.dp,
        interactionScale = 1.03f,
        modifier = modifier
    ) {
        BookTitleAndAuthors(
            book = book,
            authorNames = authorNames,
            authorStyle = MaterialTheme.typography.bodySmall,
            authorSpacing = 2.dp
        )

        if (lastChapter != null) {
            Spacer(modifier = Modifier.height(8.dp))

            val chapterTitle = lastChapter.title.ifBlank { "Chapter ${lastChapter.index + 1}" }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.Black.copy(alpha = 0.45f),
                contentColor = Color.White,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = chapterTitle,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = lastChapter.formattedRemainingDurationText,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f),
                            maxLines = 1
                        )
                    }

                    // Edge-to-edge along the bottom of the pill; the Surface clips it
                    // to the rounded corners, so no extra clip is needed.
                    if (lastChapter.progress > 0f) {
                        LinearProgressIndicator(
                            progress = { lastChapter.progress },
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = Color.White.copy(alpha = 0.3f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BookListItemCard(
    book: BookInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingContent: @Composable (() -> Unit)? = null
) {
    val authorNames = remember(book.authors) { book.authors.joinToString(", ") { it.name } }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        ),
        // widthIn must come BEFORE fillMaxWidth, otherwise fillMaxWidth pins the
        // width first and the 850.dp cap is ignored.
        modifier = modifier
            .widthIn(min = 288.dp, max = 850.dp)
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BookImage(
                coverPath = book.coverFilePath,
                // Decorative: the title is read right next to it.
                // If BookImage's parameter is non-null, make it String? .
                contentDescription = null,
                modifier = Modifier
                    .size(width = 67.dp, height = 96.dp)
                    .clip(RoundedCornerShape(8.dp))
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (authorNames.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = authorNames,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            trailingContent?.invoke()
        }
    }
}

@Preview
@Composable
private fun BookGridCardPreview() {
    AppTheme {
        Surface {
            BookGridCard(
                book = PreviewUtil.sampleBook1,
                onClick = {},
                modifier = Modifier
                    .width(180.dp)
                    .padding(16.dp)
            )
        }
    }
}

@Preview
@Composable
private fun RecentBookCardPreview() {
    AppTheme {
        Surface {
            RecentBookCard(
                book = PreviewUtil.sampleBook1,
                onClick = {},
                modifier = Modifier
                    .width(180.dp)
                    .padding(16.dp)
            )
        }
    }
}

@Preview
@Composable
private fun BookListItemCardPreview() {
    AppTheme {
        Surface {
            BookListItemCard(
                book = PreviewUtil.sampleBook1,
                onClick = {},
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}