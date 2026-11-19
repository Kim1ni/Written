package com.kmp.written.data.impl.repositories

import com.kmp.written.data.database.daos.BookDao
import com.kmp.written.data.database.entities.Book
import com.kmp.written.domain.models.BookInfo
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.ChapterInfoId
import com.kmp.written.domain.models.toDomain
import com.kmp.written.domain.models.toEntity
import com.kmp.written.domain.repositories.BookRepository
import com.kmp.written.ui.features.search.SearchFilter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

class BookRepositoryImpl(
    private val bookDao: BookDao
) : BookRepository {

    override fun book(bookId: BookInfoId): Flow<BookInfo> {
        return bookDao.book(bookId).map { it.toDomain() }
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
            authors = book.authors.map { it.toEntity() },
            tags = book.tags.map { it.toEntity() }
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
}
