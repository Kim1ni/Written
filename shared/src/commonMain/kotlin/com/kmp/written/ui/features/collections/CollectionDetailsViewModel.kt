package com.kmp.written.ui.features.collections

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kmp.written.domain.models.BookInfo
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.ChapterInfoId
import com.kmp.written.domain.models.CollectionInfo
import com.kmp.written.domain.models.CollectionInfoId
import com.kmp.written.domain.player.ChapterPlayer
import com.kmp.written.domain.player.models.PlayerChapter
import com.kmp.written.domain.repositories.BookRepository
import com.kmp.written.domain.repositories.ChapterRepository
import com.kmp.written.domain.repositories.CollectionRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CollectionDetailsUiState(
    val collection: CollectionInfo? = null,
    val allBooks: List<BookInfo> = emptyList(),
    val showAddBooksDialog: Boolean = false,
    val showEditDialog: Boolean = false,
    val editName: String = "",
    val editDescription: String = "",
    val isLoading: Boolean = true
)

class CollectionDetailsViewModel(
    private val collectionRepository: CollectionRepository,
    private val bookRepository: BookRepository,
    private val chapterRepository: ChapterRepository,
    private val chapterPlayer: ChapterPlayer
) : ViewModel() {

    private val _uiState = MutableStateFlow(CollectionDetailsUiState(isLoading = true))
    val uiState: StateFlow<CollectionDetailsUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    fun loadCollection(collectionId: CollectionInfoId) {
        loadJob?.cancel()
        _uiState.update { it.copy(isLoading = true) }

        loadJob = viewModelScope.launch {
            combine(
                collectionRepository.collections(),
                bookRepository.books()
            ) { collections, books ->
                val matching = collections.find { it.id == collectionId }
                matching to books
            }.collect { (collection, allBooks) ->
                _uiState.update { current ->
                    current.copy(
                        collection = collection,
                        allBooks = allBooks,
                        isLoading = false
                    )
                }
            }
        }
    }

    fun playAll(onReadyToNavigate: (BookInfoId, ChapterInfoId) -> Unit) {
        val collection = uiState.value.collection ?: return
        val books = collection.books
        if (books.isEmpty()) return

        viewModelScope.launch {
            val allPlayerChapters = mutableListOf<PlayerChapter>()
            for (book in books) {
                val chapters = chapterRepository.chaptersFrom(book.id, 0)
                for (chapterInfo in chapters) {
                    allPlayerChapters.add(PlayerChapter(book, chapterInfo))
                }
            }

            if (allPlayerChapters.isNotEmpty()) {
                val firstChapter = allPlayerChapters.first()
                chapterPlayer.play(allPlayerChapters)
                onReadyToNavigate(firstChapter.bookId, firstChapter.uid)
            }
        }
    }

    fun deleteCollection(onDeleted: () -> Unit) {
        val collection = uiState.value.collection ?: return
        viewModelScope.launch {
            collectionRepository.deleteCollection(collection.id)
            onDeleted()
        }
    }

    fun onOpenAddBooksDialog() {
        _uiState.update { it.copy(showAddBooksDialog = true) }
    }

    fun onDismissAddBooksDialog() {
        _uiState.update { it.copy(showAddBooksDialog = false) }
    }

    fun toggleBookInCollection(bookId: BookInfoId) {
        val collection = uiState.value.collection ?: return
        viewModelScope.launch {
            val contains = collection.books.any { it.id == bookId }
            if (contains) {
                collectionRepository.removeBookFromCollection(collection.id, bookId)
            } else {
                collectionRepository.addBookToCollection(collection.id, bookId)
            }
        }
    }

    fun onOpenEditDialog() {
        val collection = uiState.value.collection ?: return
        _uiState.update {
            it.copy(
                showEditDialog = true,
                editName = collection.name,
                editDescription = collection.description
            )
        }
    }

    fun onDismissEditDialog() {
        _uiState.update { it.copy(showEditDialog = false) }
    }

    fun onEditNameChange(name: String) {
        _uiState.update { it.copy(editName = name) }
    }

    fun onEditDescriptionChange(desc: String) {
        _uiState.update { it.copy(editDescription = desc) }
    }

    fun saveEdits() {
        val collection = uiState.value.collection ?: return
        val name = uiState.value.editName.trim()
        if (name.isBlank()) return

        viewModelScope.launch {
            collectionRepository.createCollection(
                name = name,
                description = uiState.value.editDescription.trim(),
                initialBookIds = collection.books.map { it.id }
            )
            onDismissEditDialog()
        }
    }
}
