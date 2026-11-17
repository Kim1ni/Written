package com.kmp.written.ui.features.book_details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kmp.written.domain.models.BookInfo
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.ChapterInfo
import com.kmp.written.domain.models.ChapterInfoId
import com.kmp.written.domain.models.CollectionInfo
import com.kmp.written.domain.models.CollectionInfoId
import com.kmp.written.domain.player.ChapterPlayer
import com.kmp.written.domain.player.models.PlayerChapter
import com.kmp.written.domain.repositories.BookRepository
import com.kmp.written.domain.repositories.ChapterRepository
import com.kmp.written.domain.repositories.CollectionRepository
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
    val chapters: List<ChapterInfo> = emptyList(),
    val userCollections: List<CollectionInfo> = emptyList(),
    val showAddToCollectionDialog: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class BookDetailsViewModel(
    private val bookRepository: BookRepository,
    private val chapterRepository: ChapterRepository,
    private val collectionRepository: CollectionRepository,
    private val chapterPlayer: ChapterPlayer
) : ViewModel() {

    private val _selectedBookId = MutableStateFlow<BookInfoId?>(null)
    private val _showAddToCollectionDialog = MutableStateFlow(false)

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

    private val collectionsFlow: StateFlow<List<CollectionInfo>> = collectionRepository.collections()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val uiState: StateFlow<BookDetailsUiState> = combine(
        bookFlow,
        chaptersFlow,
        collectionsFlow,
        _showAddToCollectionDialog
    ) { book, chapters, collections, showDialog ->
        BookDetailsUiState(
            book = book,
            chapters = chapters,
            userCollections = collections,
            showAddToCollectionDialog = showDialog
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BookDetailsUiState()
    )

    fun loadBook(bookId: BookInfoId) {
        _selectedBookId.value = bookId
    }

    fun onOpenAddToCollectionDialog() {
        _showAddToCollectionDialog.value = true
    }

    fun onDismissAddToCollectionDialog() {
        _showAddToCollectionDialog.value = false
    }

    fun toggleBookInCollection(collection: CollectionInfo) {
        val book = uiState.value.book ?: return
        viewModelScope.launch {
            val containsBook = collection.books.any { it.id == book.id }
            if (containsBook) {
                collectionRepository.removeBookFromCollection(collection.id, book.id)
            } else {
                collectionRepository.addBookToCollection(collection.id, book.id)
            }
        }
    }

    fun createNewCollectionAndAddBook(name: String) {
        val book = uiState.value.book ?: return
        if (name.isBlank()) return
        viewModelScope.launch {
            collectionRepository.createCollection(
                name = name.trim(),
                initialBookIds = listOf(book.id)
            )
        }
    }

    fun listen(): ChapterInfo? {
        val currentBook = uiState.value.book ?: return null
        val chapters = uiState.value.chapters
        if (chapters.isEmpty()) return null

        val lastPlayed = currentBook.lastPlayedChapter
        val targetChapter = if (lastPlayed != null) {
            chapters.find { it.id == lastPlayed.id } ?: chapters.first()
        } else {
            chapters.first()
        }

        val targetPlayerChapter = PlayerChapter(currentBook, targetChapter)
        chapterPlayer.play(targetPlayerChapter)
        return targetChapter
    }

    fun playChapter(chapter: ChapterInfo): ChapterInfoId? {
        val currentBook = uiState.value.book ?: return null
        val targetPlayerChapter = PlayerChapter(currentBook, chapter)
        chapterPlayer.play(targetPlayerChapter)
        return chapter.id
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
