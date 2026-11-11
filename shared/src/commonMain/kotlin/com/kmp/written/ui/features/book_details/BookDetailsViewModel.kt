package com.kmp.written.ui.features.book_details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kmp.written.domain.models.BookInfo
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.ChapterInfo
import com.kmp.written.domain.models.ChapterInfoId
import com.kmp.written.domain.repositories.BookRepository
import com.kmp.written.domain.repositories.ChapterRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BookDetailsUiState(
    val book: BookInfo? = null,
    val chapters: List<ChapterInfo> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class BookDetailsViewModel(
    private val bookRepository: BookRepository,
    private val chapterRepository: ChapterRepository
) : ViewModel() {

    private val _selectedBookId = MutableStateFlow<BookInfoId?>(null)

    private val bookFlow: StateFlow<BookInfo?> = _selectedBookId
        .flatMapLatest { id ->
            if (id != null) bookRepository.book(id) else flowOf(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    private val chaptersFlow: StateFlow<List<ChapterInfo>> = _selectedBookId
        .flatMapLatest { id ->
            if (id != null) chapterRepository.chaptersInBook(id) else flowOf(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val uiState: StateFlow<BookDetailsUiState> = combine(
        bookFlow,
        chaptersFlow
    ) { book, chapters ->
        BookDetailsUiState(
            book = book,
            chapters = chapters
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BookDetailsUiState()
    )

    fun loadBook(bookId: BookInfoId) {
        _selectedBookId.value = bookId
    }

    fun toggleFavorite() {
        val currentBook = uiState.value.book ?: return
        viewModelScope.launch {
            bookRepository.toggleBookMadeFavorite(currentBook.id)
        }
    }

    fun toggleBookmark(chapterId: ChapterInfoId) {
        viewModelScope.launch {
            chapterRepository.toggleChapterBookmarked(chapterId)
        }
    }
}
