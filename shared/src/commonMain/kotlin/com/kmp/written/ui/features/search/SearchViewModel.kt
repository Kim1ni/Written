package com.kmp.written.ui.features.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kmp.written.domain.models.AuthorInfo
import com.kmp.written.domain.models.BookInfo
import com.kmp.written.domain.models.CollectionInfo
import com.kmp.written.domain.models.TagInfo
import com.kmp.written.domain.repositories.AuthorRepository
import com.kmp.written.domain.repositories.BookRepository
import com.kmp.written.domain.repositories.CollectionRepository
import com.kmp.written.domain.repositories.TagRepository
import com.kmp.written.ui.components.SearchFilter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

data class SearchUiState(
    val searchQuery: String = "",
    val selectedFilter: SearchFilter? = null,
    val searchResults: List<BookInfo> = emptyList(),
    val authors: List<AuthorInfo> = emptyList(),
    val tags: List<TagInfo> = emptyList(),
    val collections: List<CollectionInfo> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModel(
    private val bookRepository: BookRepository,
    authorRepository: AuthorRepository,
    tagRepository: TagRepository,
    collectionRepository: CollectionRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _selectedFilter = MutableStateFlow<SearchFilter?>(null)

    private val authorsFlow: StateFlow<List<AuthorInfo>> = authorRepository.authors()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val tagsFlow: StateFlow<List<TagInfo>> = tagRepository.tags()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val collectionsFlow: StateFlow<List<CollectionInfo>> = collectionRepository.collections()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val searchResultsFlow: StateFlow<List<BookInfo>> = _searchQuery
        .flatMapLatest { query ->
            _selectedFilter.flatMapLatest { filter ->
                bookRepository.searchBooks(query = query, filter = filter)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val filterSourcesFlow = combine(
        authorsFlow,
        tagsFlow,
        collectionsFlow
    ) { authors, tags, collections ->
        Triple(authors, tags, collections)
    }

    val uiState: StateFlow<SearchUiState> = combine(
        _searchQuery,
        _selectedFilter,
        searchResultsFlow,
        filterSourcesFlow
    ) { query, filter, results, (authors, tags, collections) ->
        SearchUiState(
            searchQuery = query,
            selectedFilter = filter,
            searchResults = results,
            authors = authors,
            tags = tags,
            collections = collections
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SearchUiState()
    )

    fun onQueryChange(newQuery: String) {
        _searchQuery.value = newQuery
    }

    fun onFilterSelect(filter: SearchFilter?) {
        _selectedFilter.value = if (_selectedFilter.value == filter) null else filter
    }

    fun clearSearch() {
        _searchQuery.value = ""
        _selectedFilter.value = null
    }
}
