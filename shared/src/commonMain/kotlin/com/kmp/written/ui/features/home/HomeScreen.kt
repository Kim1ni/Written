package com.kmp.written.ui.features.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kmp.written.domain.models.BookFormat
import com.kmp.written.domain.models.BookInfo
import com.kmp.written.domain.models.TagInfo
import com.kmp.written.ui.components.BookGridCard
import com.kmp.written.ui.components.Empty
import com.kmp.written.ui.components.Loading
import com.kmp.written.ui.components.NavigationControls
import com.kmp.written.ui.components.RecentBookCard
import com.kmp.written.ui.components.models.DevicePreviews
import com.kmp.written.ui.components.models.PreviewUtil
import com.kmp.written.ui.components.modifiers.fadingEdges
import com.kmp.written.ui.components.modifiers.onKeyboardScroll
import com.kmp.written.ui.theme.AppTheme
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.viewmodel.koinViewModel
import written.shared.generated.resources.Res
import written.shared.generated.resources.ic_add
import written.shared.generated.resources.ic_close
import written.shared.generated.resources.ic_done

@Composable
fun HomeScreen(
    onBookClick: (BookInfo) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    val filePickerLauncher = rememberFilePickerLauncher(
        type = FileKitType.File(BookFormat.entries.map { it.value })
    ) { platformFile: PlatformFile? ->
        platformFile?.let { viewModel.importBook(it) }
    }

    if (uiState.errorMessage != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissError,
            title = {
                Text(
                    text = "Import Notice",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = uiState.errorMessage!!,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::dismissError) {
                    Text("OK")
                }
            }
        )
    }

    when {
        uiState.isLoading -> {
            Loading(
                texts = listOf(
                    "Loading library...",
                    "Fetching books...",
                    "Preparing home..."
                )
            )
        }
        else -> {
            HomeScreenContent(
                uiState = uiState,
                onTagSelect = viewModel::selectTag,
                onBookClick = onBookClick,
                onImportClick = { filePickerLauncher.launch() },
                onCancelImportClick = viewModel::cancelImport,
                modifier = modifier
            )
        }
    }
}

@Composable
fun HomeScreenContent(
    uiState: HomeUiState,
    onTagSelect: (TagInfo) -> Unit,
    onBookClick: (BookInfo) -> Unit,
    onImportClick: () -> Unit,
    onCancelImportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    val lazyGridState = rememberLazyGridState()

    LaunchedEffect(Unit) {
        try {
            focusRequester.requestFocus()
        } catch (_: Exception) {}
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Loudly Written",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                actions = {
                    Button(
                        onClick = onImportClick,
                        enabled = !uiState.isImporting,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .focusRequester(focusRequester)
                    ) {
                        if (uiState.isImporting) {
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
                            text = if (uiState.isImporting) "Importing..." else "Import",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {

            if (uiState.isImporting) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .align(Alignment.CenterHorizontally)
                        .wrapContentWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = uiState.importProgress?.message ?: "Importing book...",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium
                        )
                        IconButton(
                            onClick = onCancelImportClick,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_close),
                                contentDescription = "Cancel import",
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                LinearWavyProgressIndicator(
                    progress = { uiState.importProgress?.progress ?: 0f },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (uiState.tags.isNotEmpty()) {
                val lazyListState = rememberLazyListState()
                LazyRow(
                    state = lazyListState,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .fadingEdges(
                            scrollableState = lazyListState,
                            orientation = Orientation.Horizontal
                        )
                        .focusGroup()
                ) {
                    uiState.selectedTag?.let { tag ->
                        stickyHeader {
                            IconButton(
                                onClick = { onTagSelect(tag) }
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_close),
                                    contentDescription = "Unselect tag"
                                )
                            }
                        }
                    }
                    items(
                        items = uiState.tags,
                        key = { it.id.value }
                    ) { tag ->
                        val isSelected = uiState.selectedTag?.id == tag.id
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
                        FilterChip(
                            selected = isSelected,
                            onClick = { onTagSelect(tag) },
                            leadingIcon = {
                                AnimatedVisibility (isSelected) {
                                    Icon(
                                        painter = painterResource(Res.drawable.ic_done),
                                        contentDescription = "#${tag.name}",
                                        tint = chipTextColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            },
                            label = { Text(text = "#${tag.name}") },
                            shape = RoundedCornerShape(32.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = chipBg,
                                labelColor = chipTextColor
                            )
                        )
                    }
                }
            }

            val activeTag = uiState.selectedTag
            if (uiState.books.isEmpty() && (activeTag != null || uiState.recentBooks.isEmpty())) {
                if (activeTag != null) {
                    Empty(
                        message = "No books found with tag #${activeTag.name}",
                        actionLabel = "Clear Filter",
                        onActionClick = { onTagSelect(activeTag) }
                    )
                } else {
                    Empty(
                        message = "No books added yet.\nClick the import button above to get started.",
                        actionLabel = "Import Book",
                        onActionClick = onImportClick
                    )
                }
            } else {
                LazyVerticalGrid(
                    state = lazyGridState,
                    columns = GridCells.Adaptive(160.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .fadingEdges(
                            scrollableState = lazyGridState,
                            orientation = Orientation.Vertical
                        )
                        .focusRequester(focusRequester)
                        .onKeyboardScroll(lazyGridState, Orientation.Vertical)
                ) {
                    if (uiState.selectedTag == null) {
                        recentReads(
                            recentBooks = uiState.recentBooks,
                            onBookClick = onBookClick
                        )
                    }

                    bookItems(
                        books = uiState.books,
                        isTagSelected = uiState.selectedTag != null,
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
    recentBooks: List<BookInfo>,
    onBookClick: (BookInfo) -> Unit
) {
    if (recentBooks.isEmpty()) return

    fullWidthItem {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            val carouselState = rememberCarouselState(itemCount = { recentBooks.size })
            var maxScrollIndex by remember(recentBooks.size) { mutableIntStateOf(recentBooks.size - 1) }

            val canScrollBackward by remember(carouselState) {
                derivedStateOf { carouselState.currentItem > 0 }
            }
            val canScrollForward by remember(carouselState, maxScrollIndex) {
                derivedStateOf { carouselState.currentItem < maxScrollIndex }
            }

            val scope = rememberCoroutineScope()

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Recently read",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )

                NavigationControls(
                    canGoPrevious = canScrollBackward,
                    onPrevious = {
                        scope.launch {
                            val start = carouselState.currentItem
                            val targetIndex = (start - 1).coerceAtLeast(0)
                            if (targetIndex < start) {
                                carouselState.animateScrollToItem(targetIndex)
                                maxScrollIndex = recentBooks.size - 1
                            }
                        }
                    },
                    canGoNext = canScrollForward,
                    onNext = {
                        scope.launch {
                            val start = carouselState.currentItem
                            val targetIndex = (start + 1).coerceAtMost(recentBooks.size - 1)
                            if (targetIndex > start) {
                                carouselState.animateScrollToItem(targetIndex)
                                if (carouselState.currentItem == start) {
                                    maxScrollIndex = start
                                }
                            }
                        }
                    }
                )
            }

            HorizontalMultiBrowseCarousel(
                state = carouselState,
                preferredItemWidth = 260.dp,
                itemSpacing = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
                    .onKeyboardScroll(carouselState, Orientation.Horizontal)
                    .focusGroup()
            ) { index ->
                val book = recentBooks[index]
                RecentBookCard(
                    book = book,
                    onClick = { onBookClick(book) },
                    modifier = Modifier
                        .maskClip(MaterialTheme.shapes.extraLarge)
                )
            }
        }
    }
}

fun LazyGridScope.bookItems(
    books: List<BookInfo>,
    isTagSelected: Boolean,
    onBookClick: (BookInfo) -> Unit
) {
    if (books.isEmpty()) return

    fullWidthItem {
        Text(
            text = if (isTagSelected) "Books" else "Your other books",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
    }

    items(books, key = { it.id.value }) { book ->
        BookGridCard(
            book = book,
            onClick = { onBookClick(book) }
        )
    }
}

@DevicePreviews
@Composable
private fun HomeScreenContentPreview() {
    AppTheme {
        HomeScreenContent(
            uiState = HomeUiState(
                books = PreviewUtil.sampleBooks,
                recentBooks = PreviewUtil.sampleBooks.take(5),
                tags = PreviewUtil.sampleTags,
                selectedTag = PreviewUtil.sampleTag1
            ),
            onTagSelect = {},
            onBookClick = {},
            onImportClick = {},
            onCancelImportClick = {},
        )
    }
}
