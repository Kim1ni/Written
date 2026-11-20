package com.kmp.written.ui.features.collections

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kmp.written.domain.models.BookInfo
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.CollectionInfo
import com.kmp.written.domain.models.CollectionInfoId
import com.kmp.written.domain.repositories.BookRepository
import com.kmp.written.domain.repositories.CollectionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CollectionsUiState(
    val customCollections: List<CollectionInfo> = emptyList(),
    val allBooks: List<BookInfo> = emptyList(),
    val showCreateDialog: Boolean = false,
    val newCollectionName: String = "",
    val newCollectionDescription: String = "",
    val selectedBookIdsForNew: Set<BookInfoId> = emptySet(),
    val targetCollectionForAddBooks: CollectionInfo? = null,
    val isLoading: Boolean = true
)

class CollectionsViewModel(
    private val collectionRepository: CollectionRepository,
    bookRepository: BookRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CollectionsUiState(isLoading = true))
    val uiState: StateFlow<CollectionsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                collectionRepository.collections(),
                bookRepository.books()
            ) { collections, books ->
                collections to books
            }.collect { (collections, books) ->
                _uiState.update { currentState ->
                    currentState.copy(
                        customCollections = collections,
                        allBooks = books,
                        isLoading = false
                    )
                }
            }
        }
    }

    fun onOpenCreateDialog() {
        _uiState.update {
            it.copy(
                showCreateDialog = true,
                newCollectionName = "",
                newCollectionDescription = "",
                selectedBookIdsForNew = emptySet()
            )
        }
    }

    fun onDismissCreateDialog() {
        _uiState.update {
            it.copy(
                showCreateDialog = false,
                newCollectionName = "",
                newCollectionDescription = "",
                selectedBookIdsForNew = emptySet()
            )
        }
    }

    fun onNameChange(name: String) {
        _uiState.update { it.copy(newCollectionName = name) }
    }

    fun onDescriptionChange(desc: String) {
        _uiState.update { it.copy(newCollectionDescription = desc) }
    }

    fun toggleBookSelection(bookId: BookInfoId) {
        _uiState.update { current ->
            val updated = if (bookId in current.selectedBookIdsForNew) {
                current.selectedBookIdsForNew - bookId
            } else {
                current.selectedBookIdsForNew + bookId
            }
            current.copy(selectedBookIdsForNew = updated)
        }
    }

    fun createCollection() {
        val state = _uiState.value
        val name = state.newCollectionName.trim()
        if (name.isBlank()) return

        viewModelScope.launch {
            collectionRepository.createCollection(
                name = name,
                description = state.newCollectionDescription.trim(),
                initialBookIds = state.selectedBookIdsForNew.toList()
            )
            onDismissCreateDialog()
        }
    }

    fun onDismissAddBooksDialog() {
        _uiState.update { it.copy(targetCollectionForAddBooks = null) }
    }

    fun toggleBookInTargetCollection(collectionId: CollectionInfoId, bookId: BookInfoId) {
        val target = _uiState.value.targetCollectionForAddBooks ?: return
        viewModelScope.launch {
            val containsBook = target.books.any { it.id == bookId }
            if (containsBook) {
                collectionRepository.removeBookFromCollection(collectionId, bookId)
            } else {
                collectionRepository.addBookToCollection(collectionId, bookId)
            }
        }
    }
}
