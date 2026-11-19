package com.kmp.written.ui.features.book_details

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kmp.written.domain.models.BookInfo
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.ChapterInfo
import com.kmp.written.domain.models.ChapterInfoId
import com.kmp.written.domain.models.CollectionInfo
import com.kmp.written.ui.components.BookImage
import com.kmp.written.ui.components.ChapterListItem
import com.kmp.written.ui.components.DevicePreviews
import com.kmp.written.ui.components.PreviewUtil
import com.kmp.written.ui.theme.AppTheme
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.viewmodel.koinViewModel
import written.shared.generated.resources.Res
import written.shared.generated.resources.ic_add
import written.shared.generated.resources.ic_arrow_back
import written.shared.generated.resources.ic_favorite_filled
import written.shared.generated.resources.ic_favorite_outlined
import written.shared.generated.resources.ic_more_vert
import written.shared.generated.resources.ic_play

@Composable
fun BookDetailsScreen(
    bookId: BookInfoId,
    onBackClick: () -> Unit,
    onNavigateToPlayer: (BookInfoId, ChapterInfoId) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BookDetailsViewModel = koinViewModel()
) {
    LaunchedEffect(bookId) {
        viewModel.loadBook(bookId)
    }

    val uiState by viewModel.uiState.collectAsState()

    BookDetailsScreenContent(
        uiState = uiState,
        onBackClick = onBackClick,
        onPlayClick = {
            val targetChapter = viewModel.listen()
            val book = uiState.book
            if (book != null && targetChapter != null) {
                onNavigateToPlayer(book.id, targetChapter.id)
            }
        },
        onChapterClick = { chapter ->
            val book = uiState.book
            val playedChapterId = viewModel.playChapter(chapter)
            if (book != null && playedChapterId != null) {
                onNavigateToPlayer(book.id, playedChapterId)
            }
        },
        onFavoriteToggle = viewModel::toggleFavorite,
        onBookmarkToggle = viewModel::toggleBookmark,
        onAddToCollectionClick = viewModel::onOpenAddToCollectionDialog,
        modifier = modifier
    )

    if (uiState.showAddToCollectionDialog && uiState.book != null) {
        AddToCollectionDialog(
            book = uiState.book!!,
            userCollections = uiState.userCollections,
            onToggleCollection = viewModel::toggleBookInCollection,
            onCreateNewCollection = viewModel::createNewCollectionAndAddBook,
            onDismiss = viewModel::onDismissAddToCollectionDialog
        )
    }
}

@Composable
fun BookDetailsScreenContent(
    uiState: BookDetailsUiState,
    onBackClick: () -> Unit,
    onPlayClick: () -> Unit,
    onChapterClick: (ChapterInfo) -> Unit,
    onFavoriteToggle: () -> Unit,
    onBookmarkToggle: (ChapterInfoId) -> Unit,
    onAddToCollectionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.fillMaxSize()
    ) {
        val book = uiState.book
        val chapters = uiState.chapters

        if (book == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Book not found",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Surface
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (book.coverFilePath.isNotBlank()) {
                BookImage(
                    coverPath = book.coverFilePath,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to MaterialTheme.colorScheme.surface.copy(alpha = 0.15f),
                            0.5f to MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            1.0f to MaterialTheme.colorScheme.surface
                        )
                    )
            )

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                val isCompact = maxWidth < 900.dp
                if (isCompact) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        contentPadding = PaddingValues(bottom = 32.dp)
                    ) {
                        item(key = "book_details", contentType = "book_details") {
                            BookDetails(
                                onBackClick = onBackClick,
                                book = book,
                                onPlayClick = onPlayClick,
                                onFavoriteToggle = onFavoriteToggle,
                                onAddToCollectionClick = onAddToCollectionClick
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                        }

                        bookChapters(
                            chapters = chapters,
                            onChapterClick = onChapterClick,
                            onBookmarkToggle = onBookmarkToggle
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(32.dp)
                    ) {
                        val detailsWidth = if (this@BoxWithConstraints.maxWidth > 1000.dp) this@BoxWithConstraints.maxWidth / 3 else 320.dp
                        Column(
                            modifier = Modifier
                                .width(detailsWidth)
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            BookDetails(
                                onBackClick = onBackClick,
                                book = book,
                                onPlayClick = onPlayClick,
                                onFavoriteToggle = onFavoriteToggle,
                                onAddToCollectionClick = onAddToCollectionClick
                            )
                        }

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            contentPadding = PaddingValues(bottom = 32.dp)
                        ) {
                            bookChapters(
                                chapters = chapters,
                                onChapterClick = onChapterClick,
                                onBookmarkToggle = onBookmarkToggle
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BookDetails(
    onBackClick: () -> Unit,
    book: BookInfo,
    onPlayClick: () -> Unit,
    onFavoriteToggle: () -> Unit,
    onAddToCollectionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(book.id) {
        try {
            focusRequester.requestFocus()
        } catch (_: Exception) {}
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().focusGroup(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(
                    painter = painterResource(Res.drawable.ic_arrow_back),
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            IconButton(onClick = onAddToCollectionClick) {
                Icon(
                    painter = painterResource(Res.drawable.ic_more_vert),
                    contentDescription = "More options",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        BookImage(
            coverPath = book.coverFilePath,
            contentDescription = book.title,
            modifier = Modifier
                .size(width = 200.dp, height = 260.dp)
                .clip(RoundedCornerShape(16.dp))
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = book.title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        val authorNames = remember(book.authors) { book.authors.joinToString(", ") { it.name } }
        if (authorNames.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = authorNames,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        if (book.tags.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().focusGroup()
            ) {
                book.tags.forEach { tag ->
                    key(tag.id) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "#${tag.name}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        val lastPlayed = book.lastPlayedChapter
        val buttonText = if (lastPlayed != null && lastPlayed.title.isNotBlank()) {
            "Continue: ${lastPlayed.title}"
        } else {
            "Listen"
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.focusGroup()
        ) {
            Button(
                onClick = onPlayClick,
                shape = RoundedCornerShape(100.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
                modifier = Modifier.focusRequester(focusRequester)
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_play),
                    contentDescription = "Play",
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = buttonText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.MiddleEllipsis,
                    modifier = Modifier.width(96.dp)
                )
            }

            IconButton(
                onClick = onFavoriteToggle,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .size(48.dp)
            ) {
                Icon(
                    painter = painterResource(
                        if (book.isFavorite) Res.drawable.ic_favorite_filled else Res.drawable.ic_favorite_outlined
                    ),
                    contentDescription = "Favorite",
                    tint = if (book.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            IconButton(
                onClick = onAddToCollectionClick,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .size(48.dp)
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_add),
                    contentDescription = "Add to Playlist/Collection",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

fun LazyListScope.bookChapters(
    chapters: List<ChapterInfo>,
    onChapterClick: (ChapterInfo) -> Unit,
    onBookmarkToggle: (ChapterInfoId) -> Unit
) {
    item(key = "chapters_header", contentType = "chapters_header") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Chapters (${chapters.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
        }
    }

    items(
        items = chapters,
        key = { it.id.value },
        contentType = { "chapter_item" }
    ) { chapter ->
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.widthIn(288.dp, 850.dp)
            ) {
                ChapterListItem(
                    chapter = chapter,
                    onClick = { onChapterClick(chapter) },
                    onBookmarkToggle = { onBookmarkToggle(chapter.id) },
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth(),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                )
            }
        }
    }
}


@Composable
private fun AddToCollectionDialog(
    book: BookInfo,
    userCollections: List<CollectionInfo>,
    onToggleCollection: (CollectionInfo) -> Unit,
    onCreateNewCollection: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var showCreateField by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Add to Playlist / Collection",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Select collections for '${book.title}':",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (userCollections.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                    ) {
                        items(userCollections, key = { it.id.value }) { collection ->
                            val containsBook = collection.books.any { it.id == book.id }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleCollection(collection) }
                                    .padding(vertical = 4.dp)
                            ) {
                                Checkbox(
                                    checked = containsBook,
                                    onCheckedChange = { onToggleCollection(collection) }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = collection.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (collection.description.isNotBlank()) {
                                        Text(
                                            text = collection.description,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "No custom collections created yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (showCreateField) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("New Playlist Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (newName.isNotBlank()) {
                                onCreateNewCollection(newName)
                                newName = ""
                                showCreateField = false
                            }
                        },
                        enabled = newName.isNotBlank(),
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Create & Add")
                    }
                } else {
                    TextButton(
                        onClick = { showCreateField = true },
                        modifier = Modifier.align(Alignment.Start)
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_add),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Create New Playlist")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}

@DevicePreviews
@Composable
private fun BookDetailsScreenContentPreview() {
    AppTheme {
        BookDetailsScreenContent(
            uiState = BookDetailsUiState(
                book = PreviewUtil.sampleBook1,
                chapters = PreviewUtil.sampleChapters
            ),
            onBackClick = {},
            onPlayClick = {},
            onChapterClick = {},
            onFavoriteToggle = {},
            onBookmarkToggle = {},
            onAddToCollectionClick = {}
        )
    }
}
