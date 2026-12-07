package com.kmp.written.ui.features.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kmp.written.domain.metadata.MetadataExtractionProgress
import com.kmp.written.domain.models.BookInfo
import com.kmp.written.domain.models.TagInfo
import com.kmp.written.domain.repositories.BookAlreadyExistsException
import com.kmp.written.domain.repositories.BookRepository
import com.kmp.written.domain.repositories.TagRepository
import com.kmp.written.domain.usecases.ImportBookUseCase
import io.github.vinceglb.filekit.PlatformFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val books: List<BookInfo> = emptyList(),
    val recentBooks: List<BookInfo> = emptyList(),
    val tags: List<TagInfo> = emptyList(),
    val selectedTag: TagInfo? = null,
    val isImporting: Boolean = false,
    val importProgress: MetadataExtractionProgress? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

class HomeViewModel(
    bookRepository: BookRepository,
    tagRepository: TagRepository,
    private val importBookUseCase: ImportBookUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState(isLoading = true))
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var allBooksList: List<BookInfo> = emptyList()
    private var importJob: Job? = null

    init {
        viewModelScope.launch {
            combine(
                bookRepository.books(),
                bookRepository.recentlyPlayedBooks(limit = 8),
                tagRepository.tags()
            ) { books, recentBooks, tags ->
                Triple(books, recentBooks, tags)
            }.collect { [books, recentBooks, tags] ->
                allBooksList = books
                _uiState.update { current ->
                    val filteredBooks = filterBooks(allBooksList, recentBooks, current.selectedTag)
                    current.copy(
                        books = filteredBooks,
                        recentBooks = recentBooks,
                        tags = tags,
                        isLoading = false
                    )
                }
            }
        }

        viewModelScope.launch {
            importBookUseCase.progress.collect { progress ->
                _uiState.update { it.copy(importProgress = progress) }
            }
        }
    }

    private fun filterBooks(books: List<BookInfo>, recentBooks: List<BookInfo>, tag: TagInfo?): List<BookInfo> {
        return if (tag == null) {
            val recentIds = recentBooks.map { it.id }.toSet()
            books.filterNot { recentIds.contains(it.id) }
        } else {
            books.filter { book -> book.tags.any { it.id == tag.id } }
        }
    }

    fun importBook(file: PlatformFile) {
        importJob?.cancel()
        importJob = viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true, importProgress = null, errorMessage = null) }
            try {
                importBookUseCase.importBook(file)
            } catch (e: BookAlreadyExistsException) {
                _uiState.update { it.copy(errorMessage = e.message ?: "This book has already been imported.") }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                t.printStackTrace()
                _uiState.update { it.copy(errorMessage = t.message ?: "Failed to import book.") }
            } finally {
                _uiState.update { it.copy(isImporting = false, importProgress = null) }
            }
        }
    }

    fun cancelImport() {
        importJob?.cancel()
        importJob = null
        _uiState.update { it.copy(isImporting = false, importProgress = null) }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun selectTag(tag: TagInfo?) {
        _uiState.update { current ->
            val newTag = if (current.selectedTag?.id == tag?.id) null else tag
            current.copy(
                selectedTag = newTag,
                books = filterBooks(allBooksList, current.recentBooks, newTag)
            )
        }
    }
}
