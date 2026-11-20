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
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchUiState(
    val searchQuery: String = "",
    val selectedFilter: SearchFilter? = null,
    val searchResults: List<BookInfo> = emptyList(),
    val authors: List<AuthorInfo> = emptyList(),
    val tags: List<TagInfo> = emptyList(),
    val collections: List<CollectionInfo> = emptyList(),
    val isLoading: Boolean = true
)

class SearchViewModel(
    private val bookRepository: BookRepository,
    authorRepository: AuthorRepository,
    tagRepository: TagRepository,
    collectionRepository: CollectionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState(isLoading = true))
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            combine(
                authorRepository.authors(),
                tagRepository.tags(),
                collectionRepository.collections()
            ) { authors, tags, collections ->
                Triple(authors, tags, collections)
            }.collect { (authors, tags, collections) ->
                _uiState.update { current ->
                    current.copy(
                        authors = authors,
                        tags = tags,
                        collections = collections,
                        isLoading = false
                    )
                }
            }
        }

        performSearch("", null)
    }

    private fun performSearch(query: String, filter: SearchFilter?) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            bookRepository.searchBooks(query = query, filter = filter)
                .collect { results ->
                    _uiState.update { it.copy(searchResults = results) }
                }
        }
    }

    fun onQueryChange(newQuery: String) {
        _uiState.update { it.copy(searchQuery = newQuery) }
        performSearch(newQuery, _uiState.value.selectedFilter)
    }

    fun onFilterSelect(filter: SearchFilter?) {
        val current = _uiState.value
        val newFilter = if (current.selectedFilter == filter) null else filter
        _uiState.update { it.copy(selectedFilter = newFilter) }
        performSearch(current.searchQuery, newFilter)
    }

    fun clearSearch() {
        _uiState.update { it.copy(searchQuery = "", selectedFilter = null) }
        performSearch("", null)
    }
}
