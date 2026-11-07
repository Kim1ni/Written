package com.kmp.written.ui.features.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kmp.written.domain.models.AuthorInfo
import com.kmp.written.domain.models.BookInfo
import com.kmp.written.domain.models.TagInfo
import com.kmp.written.domain.repositories.AuthorRepository
import com.kmp.written.domain.repositories.BookRepository
import com.kmp.written.domain.repositories.TagRepository
import com.kmp.written.ui.components.SearchFilter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModel(
    private val bookRepository: BookRepository,
    authorRepository: AuthorRepository,
    tagRepository: TagRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow<SearchFilter?>(null)
    val selectedFilter: StateFlow<SearchFilter?> = _selectedFilter.asStateFlow()

    val authors: StateFlow<List<AuthorInfo>> = authorRepository.authors()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val tags: StateFlow<List<TagInfo>> = tagRepository.tags()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val searchResults: StateFlow<List<BookInfo>> = _searchQuery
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
