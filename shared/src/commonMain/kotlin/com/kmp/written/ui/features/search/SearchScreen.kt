package com.kmp.written.ui.features.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kmp.written.domain.models.AuthorInfo
import com.kmp.written.domain.models.BookInfo
import com.kmp.written.domain.models.TagInfo
import com.kmp.written.ui.components.BookListItemCard
import com.kmp.written.ui.components.DevicePreviews
import com.kmp.written.ui.components.SearchFilter
import com.kmp.written.ui.components.SearchFilterItem
import com.kmp.written.ui.components.SearchInput
import com.kmp.written.ui.theme.AppTheme
import com.kmp.written.ui.components.PreviewUtil

@Composable
fun SearchScreen(
    searchQuery: String,
    selectedFilter: SearchFilter?,
    searchResults: List<BookInfo>,
    authors: List<AuthorInfo>,
    tags: List<TagInfo>,
    onQueryChange: (String) -> Unit,
    onFilterSelect: (SearchFilter) -> Unit,
    onBookClick: (BookInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 16.dp)
        ) {
            SearchInput(
                query = searchQuery,
                onQueryChange = onQueryChange,
                onSearch = { onQueryChange(it) },
                onClearClick = { onQueryChange("") },
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .widthIn(288.dp, 850.dp)
                    .fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            val isSearching = searchQuery.isNotBlank() || selectedFilter != null

            if (!isSearching) {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .widthIn(288.dp, 850.dp)
                        .fillMaxWidth()
                ) {
                    if (authors.isNotEmpty()) {
                        authors(
                            authors = authors,
                            selectedFilter = selectedFilter,
                            onFilterSelect = onFilterSelect
                        )
                    }

                    if (tags.isNotEmpty()) {
                        tagsAndGenres(
                            tags = tags,
                            selectedFilter = selectedFilter,
                            onFilterSelect = onFilterSelect
                        )
                    }

                    allBooks(
                        searchResults = searchResults,
                        onBookClick = onBookClick
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Search Results (${searchResults.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    items(searchResults) { book ->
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

fun LazyListScope.authors(
    authors: List<AuthorInfo>,
    selectedFilter: SearchFilter?,
    onFilterSelect: (SearchFilter) -> Unit
) {
    item {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Authors",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            val authorFilters = authors.map { SearchFilter.ByAuthorInfo(it) }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(authorFilters) { authorFilter ->
                    SearchFilterItem(
                        filter = authorFilter,
                        onClick = { onFilterSelect(authorFilter) },
                        isSelected = selectedFilter == authorFilter
                    )
                }
            }
        }
    }
}

fun LazyListScope.tagsAndGenres(
    tags: List<TagInfo>,
    selectedFilter: SearchFilter?,
    onFilterSelect: (SearchFilter) -> Unit
) {
    item {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Tags & Genres",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            val tagFilters = tags.map { SearchFilter.ByTagInfo(it) }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(tagFilters) { tagFilter ->
                    SearchFilterItem(
                        filter = tagFilter,
                        onClick = { onFilterSelect(tagFilter) },
                        isSelected = selectedFilter == tagFilter
                    )
                }
            }
        }
    }
}

fun LazyListScope.allBooks(
    searchResults: List<BookInfo>,
    onBookClick: (BookInfo) -> Unit
) {
    item {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "All Books",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            searchResults.forEach { book ->
                BookListItemCard(
                    book = book,
                    onClick = { onBookClick(book) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }
    }

}

@DevicePreviews
@Composable
private fun SearchScreenPreview() {
    AppTheme {
        SearchScreen(
            searchQuery = "",
            selectedFilter = null,
            searchResults = PreviewUtil.sampleBooks,
            authors = listOf(PreviewUtil.sampleAuthor1, PreviewUtil.sampleAuthor2, PreviewUtil.sampleAuthor1, PreviewUtil.sampleAuthor2),
            tags = listOf(PreviewUtil.sampleTag1, PreviewUtil.sampleTag2, PreviewUtil.sampleTag1, PreviewUtil.sampleTag2),
            onQueryChange = {},
            onFilterSelect = {},
            onBookClick = {}
        )
    }
}