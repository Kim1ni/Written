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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CollectionsUiState(
    val customCollections: List<CollectionInfo> = emptyList(),
    val allBooks: List<BookInfo> = emptyList(),
    val favoriteBooks: List<BookInfo> = emptyList(),
    val recentlyAddedBooks: List<BookInfo> = emptyList(),
    val showCreateDialog: Boolean = false,
    val newCollectionName: String = "",
    val newCollectionDescription: String = "",
    val selectedBookIdsForNew: Set<BookInfoId> = emptySet(),
    val targetCollectionForAddBooks: CollectionInfo? = null
)

class CollectionsViewModel(
    private val collectionRepository: CollectionRepository,
    bookRepository: BookRepository
) : ViewModel() {

    private val _showCreateDialog = MutableStateFlow(false)
    private val _newCollectionName = MutableStateFlow("")
    private val _newCollectionDescription = MutableStateFlow("")
    private val _selectedBookIdsForNew = MutableStateFlow<Set<BookInfoId>>(emptySet())
    private val _targetCollectionForAddBooks = MutableStateFlow<CollectionInfo?>(null)

    private val dialogStateFlow = combine(
        _showCreateDialog,
        _newCollectionName,
        _newCollectionDescription,
        _selectedBookIdsForNew,
        _targetCollectionForAddBooks
    ) { showDialog, name, desc, selectedBooks, targetCollection ->
        Triple(showDialog, Triple(name, desc, selectedBooks), targetCollection)
    }

    val uiState: StateFlow<CollectionsUiState> = combine(
        collectionRepository.collections(),
        bookRepository.books(),
        dialogStateFlow
    ) { collections, books, (showDialog, triple, targetCollection) ->
        val (name, desc, selectedBooks) = triple
        CollectionsUiState(
            customCollections = collections,
            allBooks = books,
            favoriteBooks = books.filter { it.isFavorite },
            recentlyAddedBooks = books.sortedByDescending { it.importedAt },
            showCreateDialog = showDialog,
            newCollectionName = name,
            newCollectionDescription = desc,
            selectedBookIdsForNew = selectedBooks,
            targetCollectionForAddBooks = targetCollection
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CollectionsUiState()
    )

    fun onOpenCreateDialog() {
        _newCollectionName.value = ""
        _newCollectionDescription.value = ""
        _selectedBookIdsForNew.value = emptySet()
        _showCreateDialog.value = true
    }

    fun onDismissCreateDialog() {
        _showCreateDialog.value = false
        _newCollectionName.value = ""
        _newCollectionDescription.value = ""
        _selectedBookIdsForNew.value = emptySet()
    }

    fun onNameChange(name: String) {
        _newCollectionName.value = name
    }

    fun onDescriptionChange(desc: String) {
        _newCollectionDescription.value = desc
    }

    fun toggleBookSelection(bookId: BookInfoId) {
        val current = _selectedBookIdsForNew.value
        _selectedBookIdsForNew.value = if (bookId in current) current - bookId else current + bookId
    }

    fun createCollection() {
        val name = _newCollectionName.value.trim()
        if (name.isBlank()) return

        viewModelScope.launch {
            collectionRepository.createCollection(
                name = name,
                description = _newCollectionDescription.value.trim(),
                initialBookIds = _selectedBookIdsForNew.value.toList()
            )
            onDismissCreateDialog()
        }
    }

    fun deleteCollection(id: CollectionInfoId) {
        viewModelScope.launch {
            collectionRepository.deleteCollection(id)
        }
    }

    fun onOpenAddBooksDialog(collection: CollectionInfo) {
        _targetCollectionForAddBooks.value = collection
    }

    fun onDismissAddBooksDialog() {
        _targetCollectionForAddBooks.value = null
    }

    fun toggleBookInTargetCollection(collectionId: CollectionInfoId, bookId: BookInfoId) {
        val target = _targetCollectionForAddBooks.value ?: return
        viewModelScope.launch {
            val containsBook = target.books.any { it.id == bookId }
            if (containsBook) {
                collectionRepository.removeBookFromCollection(collectionId, bookId)
            } else {
                collectionRepository.addBookToCollection(collectionId, bookId)
            }
        }
    }

    fun removeBookFromCollection(collectionId: CollectionInfoId, bookId: BookInfoId) {
        viewModelScope.launch {
            collectionRepository.removeBookFromCollection(collectionId, bookId)
        }
    }
}
