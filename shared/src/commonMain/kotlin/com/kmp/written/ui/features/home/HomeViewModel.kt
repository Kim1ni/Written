package com.kmp.written.ui.features.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kmp.written.domain.metadata.BookMetadataReader
import com.kmp.written.domain.models.AuthorInfo
import com.kmp.written.domain.models.AuthorInfoId
import com.kmp.written.domain.models.BookInfo
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.TagInfo
import com.kmp.written.domain.models.TagInfoId
import com.kmp.written.domain.repositories.BookAlreadyExistsException
import com.kmp.written.domain.repositories.BookRepository
import com.kmp.written.domain.repositories.ChapterRepository
import com.kmp.written.domain.repositories.TagRepository
import io.github.vinceglb.filekit.PlatformFile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock

data class HomeUiState(
    val books: List<BookInfo> = emptyList(),
    val recentBooks: List<BookInfo> = emptyList(),
    val tags: List<TagInfo> = emptyList(),
    val selectedTag: TagInfo? = null,
    val isImporting: Boolean = false,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

class HomeViewModel(
    private val bookRepository: BookRepository,
    private val chapterRepository: ChapterRepository,
    tagRepository: TagRepository,
    private val metadataReader: BookMetadataReader,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState(isLoading = true))
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var allBooksList: List<BookInfo> = emptyList()

    init {
        viewModelScope.launch {
            combine(
                bookRepository.books(),
                bookRepository.recentlyPlayedBooks(limit = 8),
                tagRepository.tags()
            ) { books, recentBooks, tags ->
                Triple(books, recentBooks, tags)
            }.collect { (books, recentBooks, tags) ->
                allBooksList = books
                _uiState.update { current ->
                    val filteredBooks = filterBooks(allBooksList, current.selectedTag)
                    current.copy(
                        books = filteredBooks,
                        recentBooks = recentBooks,
                        tags = tags,
                        isLoading = false
                    )
                }
            }
        }
    }

    private fun filterBooks(books: List<BookInfo>, tag: TagInfo?): List<BookInfo> {
        return if (tag == null) {
            books
        } else {
            books.filter { book -> book.tags.any { it.id == tag.id } }
        }
    }

    fun importBook(file: PlatformFile) {
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true, errorMessage = null) }
            try {
                val bookId = BookInfoId.generate()
                val metadata = metadataReader.getBookMetadata(
                    bookId = bookId,
                    file = file
                )
                val chapters = metadataReader.getBookChapters(
                    bookId = bookId,
                    file = file
                )

                val authors = metadata.authors.map { authorName ->
                    AuthorInfo(
                        id = AuthorInfoId.generate(),
                        name = authorName
                    )
                }

                val tags = metadata.tags.map { tagName ->
                    TagInfo(
                        id = TagInfoId.generate(),
                        name = tagName
                    )
                }

                val bookInfo = BookInfo(
                    id = bookId,
                    title = metadata.title,
                    bookFilePath = metadata.filePath,
                    coverFilePath = metadata.coverPath,
                    authors = authors,
                    tags = tags,
                    format = metadata.format,
                    pageCount = metadata.pageCount,
                    language = metadata.language,
                    importedAt = Clock.System.now(),
                    isFavorite = false
                )

                bookRepository.addBook(bookInfo)
                if (chapters.isNotEmpty()) {
                    chapterRepository.addChapters(chapters)
                }
            } catch (e: BookAlreadyExistsException) {
                _uiState.update { it.copy(errorMessage = e.message ?: "This book has already been imported.") }
            } catch (t: Throwable) {
                t.printStackTrace()
                _uiState.update { it.copy(errorMessage = t.message ?: "Failed to import book.") }
            } finally {
                _uiState.update { it.copy(isImporting = false) }
            }
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun selectTag(tag: TagInfo?) {
        _uiState.update { current ->
            val newTag = if (current.selectedTag?.id == tag?.id) null else tag
            current.copy(
                selectedTag = newTag,
                books = filterBooks(allBooksList, newTag)
            )
        }
    }
}
