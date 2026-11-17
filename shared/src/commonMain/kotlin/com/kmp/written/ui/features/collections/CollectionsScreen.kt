package com.kmp.written.ui.features.collections

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kmp.written.domain.models.BookInfo
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.CollectionInfo
import com.kmp.written.domain.models.CollectionInfoId
import com.kmp.written.ui.components.BookGridCard
import com.kmp.written.ui.components.DevicePreviews
import com.kmp.written.ui.components.PreviewUtil
import com.kmp.written.ui.theme.AppTheme
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.viewmodel.koinViewModel
import written.shared.generated.resources.Res
import written.shared.generated.resources.ic_add
import written.shared.generated.resources.ic_delete_outline

@Composable
fun CollectionsScreen(
    onBookClick: (BookInfo) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CollectionsViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    CollectionsScreenContent(
        uiState = uiState,
        onCreateCollectionClick = viewModel::onOpenCreateDialog,
        onBookClick = onBookClick,
        onDeleteCollection = viewModel::deleteCollection,
        onAddBooksToCollection = viewModel::onOpenAddBooksDialog,
        modifier = modifier
    )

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

@Composable
fun CollectionsScreenContent(
    uiState: CollectionsUiState,
    onCreateCollectionClick: () -> Unit,
    onBookClick: (BookInfo) -> Unit,
    onDeleteCollection: (CollectionInfoId) -> Unit,
    onAddBooksToCollection: (CollectionInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Collections",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Button(
                    onClick = onCreateCollectionClick,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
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
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            val hasCustomCollections = uiState.customCollections.isNotEmpty()
            val hasFavoriteBooks = uiState.favoriteBooks.isNotEmpty()

            if (!hasCustomCollections && !hasFavoriteBooks) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "No custom playlists or collections yet.\nClick 'New Playlist' to organize your library!",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onCreateCollectionClick,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Create First Playlist")
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (uiState.favoriteBooks.isNotEmpty()) {
                        item {
                            CollectionSectionHeader(
                                title = "Favorites Playlist",
                                subtitle = "${uiState.favoriteBooks.size} books",
                                onDelete = null,
                                onAddBooks = null
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(top = 8.dp)
                            ) {
                                items(uiState.favoriteBooks) { book ->
                                    BookGridCard(
                                        book = book,
                                        onClick = { onBookClick(book) },
                                        modifier = Modifier.width(140.dp)
                                    )
                                }
                            }
                        }
                    }

                    items(uiState.customCollections, key = { it.id.value }) { collection ->
                        CollectionSectionHeader(
                            title = collection.name,
                            subtitle = if (collection.description.isNotBlank()) {
                                "${collection.description} • ${collection.books.size} books"
                            } else {
                                "${collection.books.size} books"
                            },
                            onDelete = { onDeleteCollection(collection.id) },
                            onAddBooks = { onAddBooksToCollection(collection) }
                        )

                        if (collection.books.isNotEmpty()) {
                            LazyRow(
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
            }
        }
    }
}

@Composable
private fun CollectionSectionHeader(
    title: String,
    subtitle: String,
    onDelete: (() -> Unit)?,
    onAddBooks: (() -> Unit)?,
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

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onAddBooks != null) {
                TextButton(onClick = onAddBooks) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_add),
                        contentDescription = "Add books",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Books")
                }
            }

            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_delete_outline),
                        contentDescription = "Delete collection",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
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
private fun AddBooksToExistingCollectionDialog(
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
                favoriteBooks = PreviewUtil.sampleBooks,
                customCollections = listOf(
                    CollectionInfo(
                        id = CollectionInfoId("1"),
                        name = "Bedtime Audiobooks",
                        description = "Calming stories to listen to",
                        books = PreviewUtil.sampleBooks.take(2)
                    )
                )
            ),
            onCreateCollectionClick = {},
            onBookClick = {},
            onDeleteCollection = {},
            onAddBooksToCollection = {}
        )
    }
}
