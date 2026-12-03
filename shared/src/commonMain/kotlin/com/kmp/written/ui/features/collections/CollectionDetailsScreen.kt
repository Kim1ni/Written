package com.kmp.written.ui.features.collections

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import com.kmp.written.ui.components.modifiers.onKeyboardScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kmp.written.domain.models.BookInfo
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.ChapterInfoId
import com.kmp.written.domain.models.CollectionInfo
import com.kmp.written.domain.models.CollectionInfoId
import com.kmp.written.ui.components.BookGridCard
import com.kmp.written.ui.components.models.DevicePreviews
import com.kmp.written.ui.components.Empty
import com.kmp.written.ui.components.Loading
import com.kmp.written.ui.components.models.PreviewUtil
import com.kmp.written.ui.components.modifiers.fadingEdges
import com.kmp.written.ui.theme.AppTheme
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.viewmodel.koinViewModel
import written.shared.generated.resources.Res
import written.shared.generated.resources.ic_add
import written.shared.generated.resources.ic_arrow_back
import written.shared.generated.resources.ic_delete_outline
import written.shared.generated.resources.ic_more_vert
import written.shared.generated.resources.ic_play

@Composable
fun CollectionDetailsScreen(
    collectionId: CollectionInfoId,
    onBackClick: () -> Unit,
    onBookClick: (BookInfo) -> Unit,
    onNavigateToPlayer: (BookInfoId, ChapterInfoId) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CollectionDetailsViewModel = koinViewModel()
) {
    LaunchedEffect(collectionId) {
        viewModel.loadCollection(collectionId)
    }

    val uiState by viewModel.uiState.collectAsState()

    when {
        uiState.isLoading -> {
            Loading(
                texts = listOf(
                    "Loading playlist...",
                    "Fetching books...",
                    "Preparing collection..."
                )
            )
        }
        uiState.collection == null -> {
            Empty(
                message = "Playlist not found",
                actionLabel = "Go Back",
                onActionClick = onBackClick
            )
        }
        else -> {
            CollectionDetailsScreenContent(
                uiState = uiState,
                onBackClick = onBackClick,
                onBookClick = onBookClick,
                onPlayAllClick = {
                    val result = viewModel.playAll()
                    if (result != null) {
                        onNavigateToPlayer(result.first.id, result.second.id)
                    }
                },
                onAddBooksClick = viewModel::onOpenAddBooksDialog,
                onEditClick = viewModel::onOpenEditDialog,
                onDeleteClick = {
                    viewModel.deleteCollection(onDeleted = onBackClick)
                },
                modifier = modifier
            )
        }
    }

    if (uiState.showAddBooksDialog && uiState.collection != null) {
        AddBooksToExistingCollectionDialog(
            collection = uiState.collection!!,
            allBooks = uiState.allBooks,
            onToggleBookInCollection = { _, bookId -> viewModel.toggleBookInCollection(bookId) },
            onDismiss = viewModel::onDismissAddBooksDialog
        )
    }

    if (uiState.showEditDialog) {
        EditCollectionDialog(
            name = uiState.editName,
            description = uiState.editDescription,
            onNameChange = viewModel::onEditNameChange,
            onDescriptionChange = viewModel::onEditDescriptionChange,
            onDismiss = viewModel::onDismissEditDialog,
            onConfirm = viewModel::saveEdits
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionDetailsScreenContent(
    uiState: CollectionDetailsUiState,
    onBackClick: () -> Unit,
    onBookClick: (BookInfo) -> Unit,
    onPlayAllClick: () -> Unit,
    onAddBooksClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val collection = uiState.collection!!
    var showMenu by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = collection.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_arrow_back),
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_more_vert),
                                contentDescription = "More options"
                            )
                        }

                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Edit Playlist") },
                                onClick = {
                                    showMenu = false
                                    onEditClick()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Delete Playlist", color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    showMenu = false
                                    onDeleteClick()
                                },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(Res.drawable.ic_delete_outline),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            )
                        }
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            val isCompact = maxWidth < 900.dp
            if (isCompact) {
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    CollectionHeader(
                        collection = collection,
                        onPlayAllClick = onPlayAllClick,
                        onAddBooksClick = onAddBooksClick,
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    CollectionBooksGrid(
                        books = collection.books,
                        onBookClick = onBookClick,
                        onAddBooksClick = onAddBooksClick,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Box(
                        modifier = Modifier.weight(1f)
                    ) {
                        CollectionHeader(
                            collection = collection,
                            onPlayAllClick = onPlayAllClick,
                            onAddBooksClick = onAddBooksClick,
                        )
                    }

                    Box(modifier = Modifier.weight(2f)) {
                        CollectionBooksGrid(
                            books = collection.books,
                            onBookClick = onBookClick,
                            onAddBooksClick = onAddBooksClick,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionHeader(
    collection: CollectionInfo,
    onPlayAllClick: () -> Unit,
    onAddBooksClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (collection.description.isNotBlank()) {
            Text(
                text = collection.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
        }

        Text(
            text = "${collection.books.size} books",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (collection.books.isNotEmpty()) {
                Button(
                    onClick = onPlayAllClick,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_play),
                        contentDescription = "Play all",
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Play All")
                }
            }

            OutlinedButton(
                onClick = onAddBooksClick,
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_add),
                    contentDescription = "Add books",
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Books")
            }
        }
    }
}

@Composable
private fun CollectionBooksGrid(
    books: List<BookInfo>,
    onBookClick: (BookInfo) -> Unit,
    onAddBooksClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (books.isEmpty()) {
        Empty(
            message = "No books added to this playlist yet.",
            actionLabel = "Add Books",
            onActionClick = onAddBooksClick,
            modifier = modifier
        )
    } else {
        val lazyGridState = rememberLazyGridState()
        LazyVerticalGrid(
            state = lazyGridState,
            columns = GridCells.Adaptive(150.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = modifier
                .fadingEdges(lazyGridState, Orientation.Vertical)
                .onKeyboardScroll(lazyGridState, Orientation.Vertical)
        ) {
            items(books) { book ->
                BookGridCard(
                    book = book,
                    onClick = { onBookClick(book) }
                )
            }
        }
    }
}

@Composable
private fun EditCollectionDialog(
    name: String,
    description: String,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Playlist") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = onNameChange,
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = onDescriptionChange,
                    label = { Text("Description (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = name.isNotBlank()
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
private fun CollectionDetailsScreenContentPreview() {
    AppTheme {
        CollectionDetailsScreenContent(
            uiState = CollectionDetailsUiState(
                collection = CollectionInfo(
                    id = CollectionInfoId("1"),
                    name = "Bedtime Audiobooks",
                    description = "Calming stories for sleep",
                    books = PreviewUtil.sampleBooks
                ),
                isLoading = false
            ),
            onBackClick = {},
            onBookClick = {},
            onPlayAllClick = {},
            onAddBooksClick = {},
            onEditClick = {},
            onDeleteClick = {}
        )
    }
}
