package com.kmp.written.ui.features.search

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import com.kmp.written.ui.components.modifiers.fadingEdges
import com.kmp.written.ui.components.modifiers.onKeyboardScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kmp.written.domain.models.AuthorInfo
import com.kmp.written.domain.models.BookInfo
import com.kmp.written.domain.models.CollectionInfo
import com.kmp.written.domain.models.TagInfo
import com.kmp.written.ui.components.BookListItemCard
import com.kmp.written.ui.components.Loading
import com.kmp.written.ui.components.NavigationControls
import com.kmp.written.ui.components.models.DevicePreviews
import com.kmp.written.ui.components.models.PreviewUtil
import com.kmp.written.ui.theme.AppTheme
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SearchScreen(
    onBookClick: (BookInfo) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    when {
        uiState.isLoading -> {
            Loading(
                texts = listOf(
                    "Searching library...",
                    "Indexing authors & tags...",
                    "Preparing search..."
                )
            )
        }
        else -> {
            SearchScreenContent(
                uiState = uiState,
                onQueryChange = viewModel::onQueryChange,
                onQueryClear = viewModel::clearSearch,
                onFilterSelect = viewModel::onFilterSelect,
                onBookClick = onBookClick,
                modifier = modifier
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreenContent(
    uiState: SearchUiState,
    onQueryChange: (String) -> Unit,
    onFilterSelect: (SearchFilter) -> Unit,
    onBookClick: (BookInfo) -> Unit,
    onQueryClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }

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
                        text = "Search",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            SearchInput(
                query = uiState.searchQuery,
                onQueryChange = onQueryChange,
                onSearch = { onQueryChange(it) },
                selectedFilter = uiState.selectedFilter,
                onFilterClear = { uiState.selectedFilter?.let { onFilterSelect(it) } },
                onClearClick = onQueryClear,
                modifier = Modifier
                    .focusRequester(focusRequester)
            )

            Spacer(modifier = Modifier.height(16.dp))

            val isSearching = uiState.searchQuery.isNotBlank() || uiState.selectedFilter != null

            if (!isSearching) {
                val defaultLazyListState = rememberLazyListState()
                LazyColumn(
                    state = defaultLazyListState,
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .widthIn(288.dp, 850.dp)
                        .fillMaxWidth()
                        .fadingEdges(
                            scrollableState = defaultLazyListState,
                            orientation = Orientation.Vertical
                        )
                        .onKeyboardScroll(defaultLazyListState, Orientation.Vertical)
                ) {
                    if (uiState.collections.isNotEmpty()) {
                        collections(
                            collections = uiState.collections,
                            selectedFilter = uiState.selectedFilter,
                            onFilterSelect = onFilterSelect
                        )
                    }

                    if (uiState.authors.isNotEmpty()) {
                        authors(
                            authors = uiState.authors,
                            selectedFilter = uiState.selectedFilter,
                            onFilterSelect = onFilterSelect
                        )
                    }

                    if (uiState.tags.isNotEmpty()) {
                        tagsAndGenres(
                            tags = uiState.tags,
                            selectedFilter = uiState.selectedFilter,
                            onFilterSelect = onFilterSelect
                        )
                    }

                    allBooks(
                        searchResults = uiState.searchResults,
                        onBookClick = onBookClick
                    )
                }
            } else {
                val resultsLazyListState = rememberLazyListState()
                LazyColumn(
                    state = resultsLazyListState,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .widthIn(288.dp, 850.dp)
                        .fillMaxWidth()
                        .fadingEdges(
                            scrollableState = resultsLazyListState,
                            orientation = Orientation.Vertical
                        )
                        .onKeyboardScroll(resultsLazyListState, Orientation.Vertical)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Search Results (${uiState.searchResults.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    items(uiState.searchResults) { book ->
                        BookListItemCard(
                            book = book,
                            onClick = { onBookClick(book) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SearchFilterSection(
    title: String,
    filters: List<SearchFilter>,
    selectedFilter: SearchFilter?,
    onFilterSelect: (SearchFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val lazyListState = rememberLazyListState()
    val canGoPrevious by remember { derivedStateOf { lazyListState.canScrollBackward } }
    val canGoNext by remember { derivedStateOf { lazyListState.canScrollForward } }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            NavigationControls(
                canGoPrevious = canGoPrevious,
                onPrevious = {
                    coroutineScope.launch {
                        val target = (lazyListState.firstVisibleItemIndex - 2).coerceAtLeast(0)
                        lazyListState.animateScrollToItem(target)
                    }
                },
                canGoNext = canGoNext,
                onNext = {
                    coroutineScope.launch {
                        val target = lazyListState.firstVisibleItemIndex + 2
                        lazyListState.animateScrollToItem(target)
                    }
                }
            )
        }

        LazyRow(
            state = lazyListState,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .fadingEdges(
                    scrollableState = lazyListState,
                    orientation = Orientation.Horizontal
                )
                .focusGroup()
        ) {
            items(filters) { filter ->
                SearchFilterItem(
                    filter = filter,
                    onClick = { onFilterSelect(filter) },
                )
            }
        }
    }
}

fun LazyListScope.collections(
    collections: List<CollectionInfo>,
    selectedFilter: SearchFilter?,
    onFilterSelect: (SearchFilter) -> Unit
) {
    item {
        SearchFilterSection(
            title = "Playlists & Collections",
            filters = collections.map { SearchFilter.ByCollectionInfo(it) },
            selectedFilter = selectedFilter,
            onFilterSelect = onFilterSelect
        )
    }
}

fun LazyListScope.authors(
    authors: List<AuthorInfo>,
    selectedFilter: SearchFilter?,
    onFilterSelect: (SearchFilter) -> Unit
) {
    item {
        SearchFilterSection(
            title = "Authors",
            filters = authors.map { SearchFilter.ByAuthorInfo(it) },
            selectedFilter = selectedFilter,
            onFilterSelect = onFilterSelect
        )
    }
}

fun LazyListScope.tagsAndGenres(
    tags: List<TagInfo>,
    selectedFilter: SearchFilter?,
    onFilterSelect: (SearchFilter) -> Unit
) {
    item {
        SearchFilterSection(
            title = "Tags & Genres",
            filters = tags.map { SearchFilter.ByTagInfo(it) },
            selectedFilter = selectedFilter,
            onFilterSelect = onFilterSelect
        )
    }
}

fun LazyListScope.allBooks(
    searchResults: List<BookInfo>,
    onBookClick: (BookInfo) -> Unit
) {
    item {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth().focusGroup()
        ) {
            Text(
                text = "All Books",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )

            searchResults.forEach { book ->
                BookListItemCard(
                    book = book,
                    onClick = { onBookClick(book) },
                )
            }
        }
    }
}

@DevicePreviews
@Composable
private fun SearchScreenContentPreview() {
    AppTheme {
        SearchScreenContent(
            uiState = SearchUiState(
                searchQuery = "",
                selectedFilter = null,
                searchResults = PreviewUtil.sampleBooks,
                authors = listOf(PreviewUtil.sampleAuthor1, PreviewUtil.sampleAuthor2),
                tags = listOf(PreviewUtil.sampleTag1, PreviewUtil.sampleTag2),
                isLoading = true,
            ),
            onQueryChange = {},
            onQueryClear = {},
            onFilterSelect = {},
            onBookClick = {}
        )
    }
}
