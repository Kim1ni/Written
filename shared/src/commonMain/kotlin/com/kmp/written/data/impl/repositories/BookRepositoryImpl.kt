package com.kmp.written.data.impl.repositories

import com.kmp.written.data.database.daos.AuthorDao
import com.kmp.written.data.database.daos.BookDao
import com.kmp.written.data.database.daos.TagDao
import com.kmp.written.data.database.entities.Book
import com.kmp.written.domain.models.BookInfo
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.ChapterInfoId
import com.kmp.written.domain.models.toDomain
import com.kmp.written.domain.models.toEntity
import com.kmp.written.domain.repositories.BookAlreadyExistsException
import com.kmp.written.domain.repositories.BookRepository
import com.kmp.written.ui.features.search.SearchFilter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

class BookRepositoryImpl(
    private val bookDao: BookDao,
    private val authorDao: AuthorDao,
    private val tagDao: TagDao
) : BookRepository {

    override fun book(bookId: BookInfoId): Flow<BookInfo?> {
        return bookDao.book(bookId).map { it?.toDomain() }
    }

    override fun books(): Flow<List<BookInfo>> {
        return bookDao.books().map { list -> list.map { it.toDomain() } }
    }

    override fun recentlyPlayedBooks(limit: Int): Flow<List<BookInfo>> {
        return bookDao.recentlyPlayedBooks(limit).map { list -> list.map { it.toDomain() } }
    }

    override fun searchBooks(query: String, filter: SearchFilter?): Flow<List<BookInfo>> {
        val flow = when (filter) {
            is SearchFilter.ByAuthorInfo -> bookDao.searchBooksByAuthor(filter.author.id, query)
            is SearchFilter.ByTagInfo -> bookDao.searchBooksByTag(filter.tag.id, query)
            is SearchFilter.ByCollectionInfo -> bookDao.searchBooksByCollection(filter.collection.id, query)
            null -> bookDao.searchBooks(query)
        }
        return flow.map { list -> list.map { it.toDomain() } }
    }

    override suspend fun addBook(book: BookInfo) {
        if (book.bookFilePath.isNotBlank()) {
            val existingByPath = bookDao.bookByPath(book.bookFilePath)
            if (existingByPath != null) {
                throw BookAlreadyExistsException(
                    bookTitle = book.title,
                    message = "'${book.title.ifBlank { "This book" }}' has already been imported."
                )
            }
        }

        val resolvedAuthors = book.authors.mapNotNull { author ->
            val trimmedName = author.name.trim()
            if (trimmedName.isBlank()) return@mapNotNull null
            val existing = authorDao.authorByName(trimmedName)
            if (existing != null) {
                existing.toDomain()
            } else {
                authorDao.upsertAuthor(author.toEntity())
                author
            }
        }

        val resolvedTags = book.tags.mapNotNull { tag ->
            val trimmedName = tag.name.trim()
            if (trimmedName.isBlank()) return@mapNotNull null
            val existing = tagDao.tagByName(trimmedName)
            if (existing != null) {
                existing.toDomain()
            } else {
                tagDao.upsertTag(tag.toEntity())
                tag
            }
        }

        bookDao.addBookWithDetails(
            book = Book(
                id = book.id,
                title = book.title,
                bookFilePath = book.bookFilePath,
                coverFilePath = book.coverFilePath,
                format = book.format,
                pageCount = book.pageCount,
                language = book.language,
                importedAt = book.importedAt,
                lastPlayedAt = book.lastPlayedAt,
                lastPlayedChapterId = book.lastPlayedChapter?.id,
                isFavorite = book.isFavorite
            ),
            authors = resolvedAuthors.map { it.toEntity() },
            tags = resolvedTags.map { it.toEntity() }
        )
    }

    override suspend fun deleteBook(bookId: BookInfoId) {
        bookDao.deleteBook(bookId)
    }

    override suspend fun favoriteBook(bookId: BookInfoId) {
        bookDao.favoriteBook(bookId)
    }

    override suspend fun unfavoriteBook(bookId: BookInfoId) {
        bookDao.unfavoriteBook(bookId)
    }

    override suspend fun toggleBookMadeFavorite(bookId: BookInfoId) {
        bookDao.toggleBookMadeFavorite(bookId)
    }

    override suspend fun updateBookLastPlayed(bookId: BookInfoId, chapterId: ChapterInfoId) {
        bookDao.updateBookLastPlayed(bookId, chapterId, Clock.System.now())
    }

    override suspend fun updateBookDetails(bookId: BookInfoId, title: String, language: String) {
        bookDao.updateBookDetails(bookId, title, language)
    }
}
