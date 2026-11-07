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
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class BookDetailsViewModel(
    private val bookRepository: BookRepository,
    private val chapterRepository: ChapterRepository
) : ViewModel() {

    private val _selectedBookId = MutableStateFlow<BookInfoId?>(null)

    val book: StateFlow<BookInfo?> = _selectedBookId
        .flatMapLatest { id ->
            if (id != null) bookRepository.book(id) else flowOf(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val chapters: StateFlow<List<ChapterInfo>> = _selectedBookId
        .flatMapLatest { id ->
            if (id != null) chapterRepository.chaptersInBook(id) else flowOf<List<ChapterInfo>>(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun loadBook(bookId: BookInfoId) {
        _selectedBookId.value = bookId
    }

    fun toggleFavorite() {
        val currentBook = book.value ?: return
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
