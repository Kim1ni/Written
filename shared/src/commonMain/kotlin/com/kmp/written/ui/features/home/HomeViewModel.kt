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
import com.kmp.written.domain.repositories.BookRepository
import com.kmp.written.domain.repositories.ChapterRepository
import com.kmp.written.domain.repositories.TagRepository
import io.github.vinceglb.filekit.PlatformFile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Clock

data class HomeUiState(
    val books: List<BookInfo> = emptyList(),
    val tags: List<TagInfo> = emptyList(),
    val selectedTag: TagInfo? = null,
    val recentBook: BookInfo? = null,
    val isImporting: Boolean = false
)

class HomeViewModel(
    private val bookRepository: BookRepository,
    private val chapterRepository: ChapterRepository,
    tagRepository: TagRepository,
    private val metadataReader: BookMetadataReader,
) : ViewModel() {

    private val _isImporting = MutableStateFlow(false)
    private val _selectedTag = MutableStateFlow<TagInfo?>(null)

    private val tagsFlow: StateFlow<List<TagInfo>> = tagRepository.tags()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val booksFlow: StateFlow<List<BookInfo>> = combine(
        bookRepository.books(),
        _selectedTag
    ) { allBooks, tag ->
        if (tag == null) {
            allBooks
        } else {
            allBooks.filter { book -> book.tags.any { it.id == tag.id } }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val recentBookFlow: StateFlow<BookInfo?> = bookRepository.books()
        .combine(_selectedTag) { allBooks, _ ->
            allBooks.maxByOrNull { it.lastPlayedAt ?: it.importedAt }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val uiState: StateFlow<HomeUiState> = combine(
        booksFlow,
        tagsFlow,
        _selectedTag,
        recentBookFlow,
        _isImporting
    ) { books, tags, selectedTag, recentBook, isImporting ->
        HomeUiState(
            books = books,
            tags = tags,
            selectedTag = selectedTag,
            recentBook = recentBook,
            isImporting = isImporting
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    fun importBook(file: PlatformFile) {
        viewModelScope.launch {
            _isImporting.value = true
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
            } catch (t: Throwable) {
                t.printStackTrace()
            } finally {
                _isImporting.value = false
            }
        }
    }

    fun selectTag(tag: TagInfo?) {
        _selectedTag.value = if (_selectedTag.value?.id == tag?.id) null else tag
    }
}
