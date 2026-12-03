package com.kmp.written.ui.features.book_details

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonColors
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.unit.dp
import com.kmp.written.domain.models.AuthorInfo
import com.kmp.written.domain.models.BookInfo
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.ChapterInfo
import com.kmp.written.domain.models.ChapterInfoId
import com.kmp.written.domain.models.CollectionInfo
import com.kmp.written.domain.models.TagInfo
import com.kmp.written.ui.components.BookImage
import com.kmp.written.ui.components.Empty
import com.kmp.written.ui.components.Loading
import com.kmp.written.ui.components.models.DevicePreviews
import com.kmp.written.ui.components.models.PreviewUtil
import com.kmp.written.ui.components.modifiers.fadingEdges
import com.kmp.written.ui.theme.AppTheme
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.viewmodel.koinViewModel
import written.shared.generated.resources.Res
import written.shared.generated.resources.ic_add
import written.shared.generated.resources.ic_arrow_back
import written.shared.generated.resources.ic_close
import written.shared.generated.resources.ic_delete_outline
import written.shared.generated.resources.ic_done
import written.shared.generated.resources.ic_edit
import written.shared.generated.resources.ic_favorite_filled
import written.shared.generated.resources.ic_favorite_outlined
import written.shared.generated.resources.ic_more_vert
import written.shared.generated.resources.ic_pause
import written.shared.generated.resources.ic_person
import written.shared.generated.resources.ic_play
import written.shared.generated.resources.ic_tag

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

    when {
        uiState.isLoading -> {
            Loading(
                texts = listOf(
                    "Loading book details...",
                    "Fetching chapters...",
                    "Preparing metadata..."
                )
            )
        }
        uiState.book == null -> {
            Empty(
                message = "Book not found",
                actionLabel = "Go Back",
                onActionClick = onBackClick
            )
        }
        else -> {
            BookDetailsScreenContent(
                uiState = uiState,
                onBackClick = onBackClick,
                onPlayClick = { viewModel.onPlayClick(onNavigateToPlayer) },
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
                onManageTagsClick = viewModel::onOpenManageTagsDialog,
                onManageAuthorsClick = viewModel::onOpenManageAuthorsDialog,
                onEditBookClick = viewModel::onOpenEditBookDialog,
                onDeleteBookClick = viewModel::onOpenDeleteConfirmationDialog,
                modifier = modifier
            )
        }
    }

    if (uiState.showAddToCollectionDialog && uiState.book != null) {
        AddToCollectionDialog(
            book = uiState.book!!,
            userCollections = uiState.userCollections,
            onToggleCollection = viewModel::toggleBookInCollection,
            onCreateNewCollection = viewModel::createNewCollectionAndAddBook,
            onDismiss = viewModel::onDismissAddToCollectionDialog
        )
    }

    if (uiState.showManageTagsDialog && uiState.book != null) {
        ManageTagsDialog(
            currentBookTags = uiState.book!!.tags,
            allTags = uiState.allTags,
            newTagName = uiState.newTagName,
            onNewTagNameChange = viewModel::onNewTagNameChange,
            onAddNewTag = viewModel::addNewTagToBook,
            onToggleTag = viewModel::toggleTagForBook,
            onDeleteTag = viewModel::deleteTag,
            onDismiss = viewModel::onDismissManageTagsDialog
        )
    }

    if (uiState.showManageAuthorsDialog && uiState.book != null) {
        ManageAuthorsDialog(
            currentBookAuthors = uiState.book!!.authors,
            allAuthors = uiState.allAuthors,
            newAuthorName = uiState.newAuthorName,
            onNewAuthorNameChange = viewModel::onNewAuthorNameChange,
            onAddNewAuthor = viewModel::addNewAuthorToBook,
            onToggleAuthor = viewModel::toggleAuthorForBook,
            onDeleteAuthor = viewModel::deleteAuthor,
            onDismiss = viewModel::onDismissManageAuthorsDialog
        )
    }

    if (uiState.showDeleteConfirmationDialog && uiState.book != null) {
        AlertDialog(
            onDismissRequest = viewModel::onDismissDeleteConfirmationDialog,
            title = {
                Text(
                    text = "Delete Book",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to delete '${uiState.book!!.title}'? This action cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteBook(onDeleted = onBackClick)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::onDismissDeleteConfirmationDialog) {
                    Text("Cancel")
                }
            }
        )
    }

    if (uiState.showEditBookDialog) {
        EditBookDialog(
            title = uiState.editTitle,
            language = uiState.editLanguage,
            onTitleChange = viewModel::onEditTitleChange,
            onLanguageChange = viewModel::onEditLanguageChange,
            onDismiss = viewModel::onDismissEditBookDialog,
            onConfirm = viewModel::saveBookEdits
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookDetailsScreenContent(
    uiState: BookDetailsUiState,
    onBackClick: () -> Unit,
    onPlayClick: () -> Unit,
    onChapterClick: (ChapterInfo) -> Unit,
    onFavoriteToggle: () -> Unit,
    onBookmarkToggle: (ChapterInfoId) -> Unit,
    onAddToCollectionClick: () -> Unit,
    onManageTagsClick: () -> Unit,
    onManageAuthorsClick: () -> Unit,
    onEditBookClick: () -> Unit,
    onDeleteBookClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val book = uiState.book!!
    val chapters = uiState.chapters

    Scaffold(
        topBar = {
            TopAppBar(
                title = { },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_arrow_back),
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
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

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp)
                ) {
                    val isCompact = maxWidth < 900.dp
                    if (isCompact) {
                        val lazyListState = rememberLazyListState()
                        LazyColumn(
                            state = lazyListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .fadingEdges(
                                    scrollableState = lazyListState,
                                    orientation = Orientation.Vertical
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            contentPadding = PaddingValues(bottom = 32.dp)
                        ) {
                            item(key = "book_details", contentType = "book_details") {
                                BookDetails(
                                    book = book,
                                    isPlaying = uiState.isPlaying,
                                    onPlayClick = onPlayClick,
                                    onFavoriteToggle = onFavoriteToggle,
                                    onAddToCollectionClick = onAddToCollectionClick,
                                    onManageTagsClick = onManageTagsClick,
                                    onManageAuthorsClick = onManageAuthorsClick,
                                    onEditBookClick = onEditBookClick,
                                    onDeleteBookClick = onDeleteBookClick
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
                                    book = book,
                                    isPlaying = uiState.isPlaying,
                                    onPlayClick = onPlayClick,
                                    onFavoriteToggle = onFavoriteToggle,
                                    onAddToCollectionClick = onAddToCollectionClick,
                                    onManageTagsClick = onManageTagsClick,
                                    onManageAuthorsClick = onManageAuthorsClick,
                                    onEditBookClick = onEditBookClick,
                                    onDeleteBookClick = onDeleteBookClick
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
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BookDetails(
    book: BookInfo,
    isPlaying: Boolean,
    onPlayClick: () -> Unit,
    onFavoriteToggle: () -> Unit,
    onAddToCollectionClick: () -> Unit,
    onManageTagsClick: () -> Unit,
    onManageAuthorsClick: () -> Unit,
    onEditBookClick: () -> Unit,
    onDeleteBookClick: () -> Unit,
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
        BookImage(
            coverPath = book.coverFilePath,
            contentDescription = book.title,
            modifier = Modifier
                .size(width = 160.dp, height = 260.dp)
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
            "Continue"
        } else {
            "Play All"
        }

        val playInteractionSource = remember { MutableInteractionSource() }
        val favoriteInteractionSource = remember { MutableInteractionSource() }
        val moreInteractionSource = remember { MutableInteractionSource() }

        var showAddMenu by remember { mutableStateOf(false) }

        ButtonGroup(
            overflowIndicator = {},
            modifier = Modifier.focusGroup()
        ) {
            customItem(
                buttonGroupContent = {
                    ToggleButton(
                        checked = isPlaying,
                        onCheckedChange = { onPlayClick() },
                        colors = ToggleButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        shapes = ToggleButtonShapes(
                            shape = RoundedCornerShape(50),
                            pressedShape = RoundedCornerShape(15),
                            checkedShape = RoundedCornerShape(30),
                        ),
                        modifier = Modifier
                            .height(56.dp)
                            .animateWidth(interactionSource = playInteractionSource)
                            .focusRequester(focusRequester),
                        interactionSource = playInteractionSource,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (isPlaying) Res.drawable.ic_pause else Res.drawable.ic_play
                                ),
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isPlaying) "Pause" else buttonText,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                },
                menuContent = { },
            )

            customItem(
                buttonGroupContent = {
                    ToggleButton(
                        checked = book.isFavorite,
                        onCheckedChange = { onFavoriteToggle() },
                        colors = ToggleButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            checkedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            checkedContentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        ),
                        shapes = ToggleButtonShapes(
                            shape = RoundedCornerShape(50),
                            pressedShape = RoundedCornerShape(12),
                            checkedShape = RoundedCornerShape(38),
                        ),
                        modifier = Modifier
                            .size(56.dp)
                            .animateWidth(interactionSource = favoriteInteractionSource),
                        interactionSource = favoriteInteractionSource,
                    ) {
                        Icon(
                            painter = painterResource(
                                if (book.isFavorite) Res.drawable.ic_favorite_filled else Res.drawable.ic_favorite_outlined
                            ),
                            contentDescription = "Favorite",
                        )
                    }
                },
                menuContent = { },
            )

            customItem(
                buttonGroupContent = {
                    Box {
                        ToggleButton(
                            checked = showAddMenu,
                            onCheckedChange = { showAddMenu = !showAddMenu },
                            colors = ToggleButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                checkedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                checkedContentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            shapes = ToggleButtonShapes(
                                shape = RoundedCornerShape(100.dp),
                                pressedShape = RoundedCornerShape(20.dp),
                                checkedShape = RoundedCornerShape(100.dp),
                            ),
                            modifier = Modifier
                                .size(56.dp)
                                .animateWidth(interactionSource = moreInteractionSource),
                            interactionSource = moreInteractionSource,
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_more_vert),
                                contentDescription = "More options",
                            )
                        }

                        DropdownMenuPopup(
                            expanded = showAddMenu,
                            onDismissRequest = { showAddMenu = false },
                        ) {
                            DropdownMenuGroup(
                                shapes = MenuDefaults.groupShape(0, 2)
                            ) {
                                DropdownMenuItem(
                                    onClick = {
                                        showAddMenu = false
                                        onAddToCollectionClick()
                                    },
                                    text = { Text("Add to Playlist") },
                                    shape = MenuDefaults.itemShape(0, 3).shape,
                                    leadingIcon = {
                                        Icon(
                                            painter = painterResource(Res.drawable.ic_add),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                )
                                DropdownMenuItem(
                                    onClick = {
                                        showAddMenu = false
                                        onManageTagsClick()
                                    },
                                    text = { Text("Manage Tags") },
                                    shape = MenuDefaults.itemShape(1, 3).shape,
                                    leadingIcon = {
                                        Icon(
                                            painter = painterResource(Res.drawable.ic_tag),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                )
                                DropdownMenuItem(
                                    onClick = {
                                        showAddMenu = false
                                        onManageAuthorsClick()
                                    },
                                    text = { Text("Manage Authors") },
                                    shape = MenuDefaults.itemShape(2, 3).shape,
                                    leadingIcon = {
                                        Icon(
                                            painter = painterResource(Res.drawable.ic_person),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                )
                            }

                            Spacer(modifier = Modifier.height(MenuDefaults.GroupSpacing))

                            DropdownMenuGroup(
                                shapes = MenuDefaults.groupShape(1, 2)
                            ) {
                                DropdownMenuItem(
                                    onClick = {
                                        showAddMenu = false
                                        onEditBookClick()
                                    },
                                    text = { Text("Edit Book") },
                                    shape = MenuDefaults.itemShape(0, 2).shape,
                                    leadingIcon = {
                                        Icon(
                                            painter = painterResource(Res.drawable.ic_edit),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                )
                                DropdownMenuItem(
                                    onClick = {
                                        showAddMenu = false
                                        onDeleteBookClick()
                                    },
                                    text = {
                                        Text(
                                            text = "Delete Book",
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    shape = MenuDefaults.itemShape(1, 2).shape,
                                    leadingIcon = {
                                        Icon(
                                            painter = painterResource(Res.drawable.ic_delete_outline),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }
                },
                menuContent = { },
            )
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

@Composable
fun ManageTagsDialog(
    currentBookTags: List<TagInfo>,
    allTags: List<TagInfo>,
    newTagName: String,
    onNewTagNameChange: (String) -> Unit,
    onAddNewTag: () -> Unit,
    onToggleTag: (TagInfo) -> Unit,
    onDeleteTag: (TagInfo) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Manage Book Tags",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newTagName,
                        onValueChange = onNewTagNameChange,
                        label = { Text("New Tag") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = onAddNewTag,
                        enabled = newTagName.isNotBlank(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Add")
                    }
                }

                if (allTags.isNotEmpty()) {
                    Text(
                        text = "Select from existing tags:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Adaptive(minSize = 100.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalItemSpacing = 8.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                    ) {
                        items(allTags, key = { it.id.value }) { tag ->
                            val isSelected = currentBookTags.any { it.id == tag.id || it.name.equals(tag.name, ignoreCase = true) }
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
                                    .clickable { onToggleTag(tag) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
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
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = "#${tag.name}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = chipTextColor
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .clickable { onDeleteTag(tag) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            painter = painterResource(Res.drawable.ic_close),
                                            contentDescription = "Delete tag",
                                            tint = chipTextColor.copy(alpha = 0.7f),
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        }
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

@Composable
fun ManageAuthorsDialog(
    currentBookAuthors: List<AuthorInfo>,
    allAuthors: List<AuthorInfo>,
    newAuthorName: String,
    onNewAuthorNameChange: (String) -> Unit,
    onAddNewAuthor: () -> Unit,
    onToggleAuthor: (AuthorInfo) -> Unit,
    onDeleteAuthor: (AuthorInfo) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Manage Book Authors",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newAuthorName,
                        onValueChange = onNewAuthorNameChange,
                        label = { Text("New Author") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = onAddNewAuthor,
                        enabled = newAuthorName.isNotBlank(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Add")
                    }
                }

                if (allAuthors.isNotEmpty()) {
                    Text(
                        text = "Select from existing authors:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Adaptive(minSize = 120.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalItemSpacing = 8.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                    ) {
                        items(allAuthors, key = { it.id.value }) { author ->
                            val isSelected = currentBookAuthors.any { it.id == author.id || it.name.equals(author.name, ignoreCase = true) }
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
                                    .clickable { onToggleAuthor(author) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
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
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = author.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = chipTextColor
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .clickable { onDeleteAuthor(author) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            painter = painterResource(Res.drawable.ic_close),
                                            contentDescription = "Delete author",
                                            tint = chipTextColor.copy(alpha = 0.7f),
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        }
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

@Composable
fun EditBookDialog(
    title: String,
    language: String,
    onTitleChange: (String) -> Unit,
    onLanguageChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Edit Book Details",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = onTitleChange,
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = language,
                    onValueChange = onLanguageChange,
                    label = { Text("Language") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = title.isNotBlank(),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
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
                chapters = PreviewUtil.sampleChapters,
                isLoading = false,
            ),
            onBackClick = {},
            onPlayClick = {},
            onChapterClick = {},
            onFavoriteToggle = {},
            onBookmarkToggle = {},
            onAddToCollectionClick = {},
            onManageTagsClick = {},
            onManageAuthorsClick = {},
            onEditBookClick = {},
            onDeleteBookClick = {},
        )
    }
}