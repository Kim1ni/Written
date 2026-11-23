package com.kmp.written.domain.repositories

import com.kmp.written.domain.models.BookInfo
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.ChapterInfoId
import com.kmp.written.ui.features.search.SearchFilter
import kotlinx.coroutines.flow.Flow

class BookAlreadyExistsException(
    val bookTitle: String = "",
    message: String = "This book has already been added to your library."
) : Exception(message)

interface BookRepository {

    fun book(bookId: BookInfoId): Flow<BookInfo?>

    fun books(): Flow<List<BookInfo>>

    fun recentlyPlayedBooks(limit: Int = 8): Flow<List<BookInfo>>

    fun searchBooks(query: String = "", filter: SearchFilter? = null): Flow<List<BookInfo>>

    suspend fun addBook(book: BookInfo)

    suspend fun deleteBook(bookId: BookInfoId)

    suspend fun favoriteBook(bookId: BookInfoId)

    suspend fun unfavoriteBook(bookId: BookInfoId)

    suspend fun toggleBookMadeFavorite(bookId: BookInfoId)

    suspend fun updateBookLastPlayed(bookId: BookInfoId, chapterId: ChapterInfoId)

    suspend fun updateBookDetails(bookId: BookInfoId, title: String, language: String)

}
