package com.kmp.written.ui.features.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Devices.DESKTOP
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kmp.written.domain.models.BookFormat
import com.kmp.written.domain.models.BookInfo
import com.kmp.written.domain.models.TagInfo
import com.kmp.written.ui.components.BookGridCard
import com.kmp.written.ui.components.DevicePreviews
import com.kmp.written.ui.components.PreviewUtil
import com.kmp.written.ui.components.RecentBookHeroCard
import com.kmp.written.ui.theme.AppTheme
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import org.jetbrains.compose.resources.painterResource
import written.shared.generated.resources.Res
import written.shared.generated.resources.ic_add
import written.shared.generated.resources.ic_done

@Composable
fun HomeScreen(
    books: List<BookInfo>,
    tags: List<TagInfo>,
    selectedTag: TagInfo?,
    recentBook: BookInfo?,
    onTagSelect: (TagInfo) -> Unit,
    onBookClick: (BookInfo) -> Unit,
    onImportFile: (PlatformFile) -> Unit,
    modifier: Modifier = Modifier,
    isImporting: Boolean = false
) {
    val filePickerLauncher = rememberFilePickerLauncher(
        type = FileKitType.File(BookFormat.entries.map { it.value })
    ) { platformFile: PlatformFile? ->
        platformFile?.let { onImportFile(it) }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Loudly Written",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Button(
                    onClick = { filePickerLauncher.launch() },
                    enabled = !isImporting,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    if (isImporting) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            painter = painterResource(Res.drawable.ic_add),
                            contentDescription = "Import",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isImporting) "Importing..." else "Import",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (isImporting) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (tags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal=16.dp, vertical = 8.dp)
                ) {
                    tags.forEach { tag ->
                        val isSelected = selectedTag?.id == tag.id
                        val chipBg = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                        val chipTextColor = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(32.dp))
                                .background(chipBg)
                                .clickable { onTagSelect(tag) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isSelected) {
                                    Icon(
                                        painter = painterResource(Res.drawable.ic_done),
                                        contentDescription = null,
                                        tint = chipTextColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text(
                                    text = "#${tag.name}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = chipTextColor
                                )
                            }
                        }
                    }
                }
            }

            if (books.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No books added yet.\nClick the import button above to get started.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(183.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    recentReads(
                        recentBook = recentBook,
                        onBookClick = onBookClick
                    )

                    bookItems(
                        books = books,
                        onBookClick = onBookClick
                    )
                }
            }
        }
    }
}

/**
 * An item that occupies the entire width.
 */
fun LazyGridScope.fullWidthItem(key: Any? = null, contentType: Any? = null, content: @Composable LazyGridItemScope.() -> Unit) = item(
    span = { GridItemSpan(this.maxLineSpan) },
    key = key,
    contentType = contentType,
    content = content,
)

fun LazyGridScope.recentReads(
    recentBook: BookInfo?,
    onBookClick: (BookInfo) -> Unit
) {
    fullWidthItem {
        Text(
            text = "Recent reads",
            style = MaterialTheme.typography.titleLarge
        )
    }

    if (recentBook != null) {
        fullWidthItem {
            RecentBookHeroCard(
                book = recentBook,
                onClick = { onBookClick(recentBook) },
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
    }
}

fun LazyGridScope.bookItems(
    books: List<BookInfo>,
    onBookClick: (BookInfo) -> Unit
) {
    fullWidthItem {
        Text(
            text = "Your other books",
            style = MaterialTheme.typography.titleLarge
        )
    }

    items(books) { book ->
        BookGridCard(
            book = book,
            onClick = { onBookClick(book) },
            modifier = Modifier.widthIn(160.dp, 240.dp)
        )
    }
}

@DevicePreviews
@Composable
private fun HomeScreenPreview() {
    AppTheme {
        HomeScreen(
            books = PreviewUtil.sampleBookList,
            tags = PreviewUtil.sampleTags,
            selectedTag = PreviewUtil.sampleTag1,
            recentBook = PreviewUtil.sampleBook1,
            onTagSelect = {},
            onBookClick = {},
            onImportFile = {}
        )
    }
}
