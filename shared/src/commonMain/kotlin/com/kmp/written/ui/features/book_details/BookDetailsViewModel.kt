package com.kmp.written.ui.features.book_details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kmp.written.domain.models.AuthorInfo
import com.kmp.written.domain.models.AuthorInfoId
import com.kmp.written.domain.models.BookInfo
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.ChapterInfo
import com.kmp.written.domain.models.ChapterInfoId
import com.kmp.written.domain.models.CollectionInfo
import com.kmp.written.domain.models.TagInfo
import com.kmp.written.domain.models.TagInfoId
import com.kmp.written.domain.player.ChapterPlayer
import com.kmp.written.domain.player.models.PlayerChapter
import com.kmp.written.domain.repositories.AuthorRepository
import com.kmp.written.domain.repositories.BookRepository
import com.kmp.written.domain.repositories.ChapterRepository
import com.kmp.written.domain.repositories.CollectionRepository
import com.kmp.written.domain.repositories.TagRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BookDetailsUiState(
    val book: BookInfo? = null,
    val chapters: List<ChapterInfo> = emptyList(),
    val userCollections: List<CollectionInfo> = emptyList(),
    val allAuthors: List<AuthorInfo> = emptyList(),
    val allTags: List<TagInfo> = emptyList(),
    val isPlaying: Boolean = false,
    val showAddToCollectionDialog: Boolean = false,
    val showManageTagsDialog: Boolean = false,
    val showManageAuthorsDialog: Boolean = false,
    val showDeleteConfirmationDialog: Boolean = false,
    val showEditBookDialog: Boolean = false,
    val editTitle: String = "",
    val editLanguage: String = "",
    val newTagName: String = "",
    val newAuthorName: String = "",
    val isLoading: Boolean = true
)

class BookDetailsViewModel(
    private val bookRepository: BookRepository,
    private val chapterRepository: ChapterRepository,
    private val collectionRepository: CollectionRepository,
    private val authorRepository: AuthorRepository,
    private val tagRepository: TagRepository,
    val chapterPlayer: ChapterPlayer
) : ViewModel() {

    private val _uiState = MutableStateFlow(BookDetailsUiState(isLoading = true))
    val uiState: StateFlow<BookDetailsUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            combine(
                authorRepository.authors(),
                tagRepository.tags()
            ) { authors, tags ->
                authors to tags
            }.collect { (authors, tags) ->
                _uiState.update { current ->
                    current.copy(
                        allAuthors = authors,
                        allTags = tags
                    )
                }
            }
        }
    }

    fun loadBook(bookId: BookInfoId) {
        loadJob?.cancel()
        _uiState.update { it.copy(isLoading = true) }

        loadJob = viewModelScope.launch {
            combine(
                bookRepository.book(bookId),
                chapterRepository.chaptersInBook(bookId),
                collectionRepository.collections(),
                chapterPlayer.playerState
            ) { book, chapters, collections, playerState ->
                val isPlayingThisBook = playerState.isPlaying &&
                        chapters.any { it.id == playerState.currentChapter?.uid }
                Triple(book, chapters, collections) to isPlayingThisBook
            }.collect { (triple, isPlaying) ->
                val (book, chapters, collections) = triple
                _uiState.update { current ->
                    current.copy(
                        book = book,
                        chapters = chapters,
                        userCollections = collections,
                        isPlaying = isPlaying,
                        isLoading = false
                    )
                }
            }
        }
    }

    fun onOpenAddToCollectionDialog() {
        _uiState.update { it.copy(showAddToCollectionDialog = true) }
    }

    fun onDismissAddToCollectionDialog() {
        _uiState.update { it.copy(showAddToCollectionDialog = false) }
    }

    fun onOpenManageTagsDialog() {
        _uiState.update { it.copy(showManageTagsDialog = true, newTagName = "") }
    }

    fun onDismissManageTagsDialog() {
        _uiState.update { it.copy(showManageTagsDialog = false, newTagName = "") }
    }

    fun onNewTagNameChange(name: String) {
        _uiState.update { it.copy(newTagName = name) }
    }

    fun toggleTagForBook(tag: TagInfo) {
        val book = uiState.value.book ?: return
        viewModelScope.launch {
            val contains = book.tags.any { it.id == tag.id || it.name.equals(tag.name, ignoreCase = true) }
            if (contains) {
                tagRepository.removeTagFromBook(book.id, tag.id)
            } else {
                tagRepository.addTagToBook(book.id, tag)
            }
        }
    }

    fun addNewTagToBook() {
        val name = uiState.value.newTagName.trim()
        val book = uiState.value.book ?: return
        if (name.isBlank()) return

        viewModelScope.launch {
            val newTag = TagInfo(id = TagInfoId.generate(), name = name)
            tagRepository.addTagToBook(book.id, newTag)
            _uiState.update { it.copy(newTagName = "") }
        }
    }

    fun onOpenManageAuthorsDialog() {
        _uiState.update { it.copy(showManageAuthorsDialog = true, newAuthorName = "") }
    }

    fun onDismissManageAuthorsDialog() {
        _uiState.update { it.copy(showManageAuthorsDialog = false, newAuthorName = "") }
    }

    fun onNewAuthorNameChange(name: String) {
        _uiState.update { it.copy(newAuthorName = name) }
    }

    fun toggleAuthorForBook(author: AuthorInfo) {
        val book = uiState.value.book ?: return
        viewModelScope.launch {
            val contains = book.authors.any { it.id == author.id || it.name.equals(author.name, ignoreCase = true) }
            if (contains) {
                authorRepository.removeAuthorFromBook(book.id, author.id)
            } else {
                authorRepository.addAuthorToBook(book.id, author)
            }
        }
    }

    fun addNewAuthorToBook() {
        val name = uiState.value.newAuthorName.trim()
        val book = uiState.value.book ?: return
        if (name.isBlank()) return

        viewModelScope.launch {
            val newAuthor = AuthorInfo(id = AuthorInfoId.generate(), name = name)
            authorRepository.addAuthorToBook(book.id, newAuthor)
            _uiState.update { it.copy(newAuthorName = "") }
        }
    }

    fun deleteTag(tag: TagInfo) {
        viewModelScope.launch {
            tagRepository.deleteTag(tag.id)
        }
    }

    fun deleteAuthor(author: AuthorInfo) {
        viewModelScope.launch {
            authorRepository.deleteAuthor(author.id)
        }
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

    fun onPlayClick(onNavigateToPlayer: (BookInfoId, ChapterInfoId) -> Unit) {
        val currentBook = uiState.value.book ?: return
        val currentChapter = chapterPlayer.playerState.value.currentChapter
        val isCurrentlyPlayingThisBook = uiState.value.isPlaying

        if (isCurrentlyPlayingThisBook) {
            chapterPlayer.pause()
        } else if (currentChapter != null && uiState.value.chapters.any { it.id == currentChapter.uid }) {
            chapterPlayer.play()
        } else {
            val targetChapter = listen()
            if (targetChapter != null) {
                onNavigateToPlayer(currentBook.id, targetChapter.id)
            }
        }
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

    fun onOpenEditBookDialog() {
        val book = uiState.value.book ?: return
        _uiState.update {
            it.copy(
                showEditBookDialog = true,
                editTitle = book.title,
                editLanguage = book.language
            )
        }
    }

    fun onDismissEditBookDialog() {
        _uiState.update { it.copy(showEditBookDialog = false) }
    }

    fun onEditTitleChange(title: String) {
        _uiState.update { it.copy(editTitle = title) }
    }

    fun onEditLanguageChange(language: String) {
        _uiState.update { it.copy(editLanguage = language) }
    }

    fun saveBookEdits() {
        val currentBook = uiState.value.book ?: return
        val newTitle = uiState.value.editTitle.trim()
        val newLanguage = uiState.value.editLanguage.trim()
        if (newTitle.isBlank()) return

        viewModelScope.launch {
            bookRepository.updateBookDetails(
                bookId = currentBook.id,
                title = newTitle,
                language = newLanguage
            )
            _uiState.update { it.copy(showEditBookDialog = false) }
        }
    }

    fun onOpenDeleteConfirmationDialog() {
        _uiState.update { it.copy(showDeleteConfirmationDialog = true) }
    }

    fun onDismissDeleteConfirmationDialog() {
        _uiState.update { it.copy(showDeleteConfirmationDialog = false) }
    }

    fun deleteBook(onDeleted: () -> Unit) {
        val book = uiState.value.book ?: return
        viewModelScope.launch {
            bookRepository.deleteBook(book.id)
            _uiState.update { it.copy(showDeleteConfirmationDialog = false) }
            onDeleted()
        }
    }
}
