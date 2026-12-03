package com.kmp.written.ui.features.collections

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import com.kmp.written.ui.components.modifiers.fadingEdges
import com.kmp.written.ui.components.modifiers.onKeyboardScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kmp.written.domain.models.BookInfo
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.CollectionInfo
import com.kmp.written.domain.models.CollectionInfoId
import com.kmp.written.ui.components.BookGridCard
import com.kmp.written.ui.components.models.DevicePreviews
import com.kmp.written.ui.components.Empty
import com.kmp.written.ui.components.Loading
import com.kmp.written.ui.components.NavigationControls
import com.kmp.written.ui.components.models.PreviewUtil
import com.kmp.written.ui.theme.AppTheme
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.viewmodel.koinViewModel
import written.shared.generated.resources.Res
import written.shared.generated.resources.ic_add

@Composable
fun CollectionsScreen(
    onBookClick: (BookInfo) -> Unit,
    onCollectionClick: (CollectionInfo) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CollectionsViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    when {
        uiState.isLoading -> {
            Loading(
                texts = listOf(
                    "Loading collections...",
                    "Organizing playlists...",
                    "Fetching library..."
                )
            )
        }
        uiState.customCollections.isEmpty() -> {
            Empty(
                message = "No custom playlists or collections yet.\nClick 'New Playlist' to organize your library!",
                actionLabel = "Create First Playlist",
                onActionClick = viewModel::onOpenCreateDialog
            )
        }
        else -> {
            CollectionsScreenContent(
                uiState = uiState,
                onCreateCollectionClick = viewModel::onOpenCreateDialog,
                onBookClick = onBookClick,
                onCollectionClick = onCollectionClick,
                modifier = modifier
            )
        }
    }

    if (uiState.showCreateDialog) {
        CreateCollectionDialog(
            name = uiState.newCollectionName,
            description = uiState.newCollectionDescription,
            allBooks = uiState.allBooks,
            selectedBookIds = uiState.selectedBookIdsForNew,
            onNameChange = viewModel::onNameChange,
            onDescriptionChange = viewModel::onDescriptionChange,
            onToggleBookSelection = viewModel::toggleBookSelection,
            onDismiss = viewModel::onDismissCreateDialog,
            onConfirm = viewModel::createCollection
        )
    }

    if (uiState.targetCollectionForAddBooks != null) {
        AddBooksToExistingCollectionDialog(
            collection = uiState.targetCollectionForAddBooks!!,
            allBooks = uiState.allBooks,
            onToggleBookInCollection = viewModel::toggleBookInTargetCollection,
            onDismiss = viewModel::onDismissAddBooksDialog
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionsScreenContent(
    uiState: CollectionsUiState,
    onCreateCollectionClick: () -> Unit,
    onBookClick: (BookInfo) -> Unit,
    onCollectionClick: (CollectionInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Collections",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                },
                actions = {
                    Button(
                        onClick = onCreateCollectionClick,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_add),
                            contentDescription = "Create playlist",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "New Playlist",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val lazyListState = rememberLazyListState()
            LazyColumn(
                state = lazyListState,
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .fadingEdges(
                        scrollableState = lazyListState,
                        orientation = Orientation.Vertical
                    )
                    .onKeyboardScroll(lazyListState, Orientation.Vertical)
            ) {
                items(uiState.customCollections, key = { it.id.value }) { collection ->
                    CustomCollectionRow(
                        collection = collection,
                        onBookClick = onBookClick,
                        onCollectionClick = onCollectionClick
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomCollectionRow(
    collection: CollectionInfo,
    onBookClick: (BookInfo) -> Unit,
    onCollectionClick: (CollectionInfo) -> Unit
) {
    val listState = rememberLazyListState()
    val canScrollBackward by remember(listState) { derivedStateOf { listState.canScrollBackward } }
    val canScrollForward by remember(listState) { derivedStateOf { listState.canScrollForward } }
    val scope = rememberCoroutineScope()

    Column {
        CollectionSectionHeader(
            title = collection.name,
            subtitle = if (collection.description.isNotBlank()) {
                "${collection.description} • ${collection.books.size} books"
            } else {
                "${collection.books.size} books"
            },
            canGoPrevious = canScrollBackward,
            onPrevious = {
                scope.launch {
                    val target = (listState.firstVisibleItemIndex - 1).coerceAtLeast(0)
                    listState.animateScrollToItem(target)
                }
            },
            canGoNext = canScrollForward,
            onNext = {
                scope.launch {
                    val target = (listState.firstVisibleItemIndex + 1).coerceAtMost(collection.books.size - 1)
                    listState.animateScrollToItem(target)
                }
            },
            onMoreClick = { onCollectionClick(collection) }
        )

        if (collection.books.isNotEmpty()) {
            LazyRow(
                state = listState,
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(top = 8.dp)
            ) {
                items(collection.books) { book ->
                    BookGridCard(
                        book = book,
                        onClick = { onBookClick(book) },
                        modifier = Modifier.width(140.dp)
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No books added to this playlist yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CollectionSectionHeader(
    title: String,
    subtitle: String,
    canGoPrevious: Boolean,
    onPrevious: () -> Unit,
    canGoNext: Boolean,
    onNext: () -> Unit,
    onMoreClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onMoreClick != null) {
                OutlinedButton(
                    onClick = onMoreClick,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "More",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            NavigationControls(
                canGoPrevious = canGoPrevious,
                onPrevious = onPrevious,
                canGoNext = canGoNext,
                onNext = onNext
            )
        }
    }
}

@Composable
private fun CreateCollectionDialog(
    name: String,
    description: String,
    allBooks: List<BookInfo>,
    selectedBookIds: Set<BookInfoId>,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onToggleBookSelection: (BookInfoId) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "New Playlist / Collection",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = onNameChange,
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = onDescriptionChange,
                    label = { Text("Description (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (allBooks.isNotEmpty()) {
                    Text(
                        text = "Add Books:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                    ) {
                        items(allBooks, key = { it.id.value }) { book ->
                            val isSelected = book.id in selectedBookIds
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleBookSelection(book.id) }
                                    .padding(vertical = 4.dp)
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { onToggleBookSelection(book.id) }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = book.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = name.isNotBlank()
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
internal fun AddBooksToExistingCollectionDialog(
    collection: CollectionInfo,
    allBooks: List<BookInfo>,
    onToggleBookInCollection: (CollectionInfoId, BookInfoId) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Manage Playlist: ${collection.name}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            if (allBooks.isEmpty()) {
                Text(
                    text = "No books available in library.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                ) {
                    items(allBooks, key = { it.id.value }) { book ->
                        val containsBook = collection.books.any { it.id == book.id }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleBookInCollection(collection.id, book.id) }
                                .padding(vertical = 4.dp)
                        ) {
                            Checkbox(
                                checked = containsBook,
                                onCheckedChange = { onToggleBookInCollection(collection.id, book.id) }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = book.title,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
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

@DevicePreviews
@Composable
private fun CollectionsScreenContentPreview() {
    AppTheme {
        CollectionsScreenContent(
            uiState = CollectionsUiState(
                customCollections = listOf(
                    CollectionInfo(
                        id = CollectionInfoId("1"),
                        name = "Bedtime Audiobooks",
                        description = "Calming stories to listen to",
                        books = PreviewUtil.sampleBooks.take(2)
                    )
                ),
                isLoading = false
            ),
            onCreateCollectionClick = {},
            onBookClick = {},
            onCollectionClick = {}
        )
    }
}
