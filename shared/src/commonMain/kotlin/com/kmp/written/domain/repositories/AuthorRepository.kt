package com.kmp.written.domain.repositories

import com.kmp.written.domain.models.AuthorInfo
import com.kmp.written.domain.models.AuthorInfoId
import com.kmp.written.domain.models.BookInfo
import com.kmp.written.domain.models.BookInfoId
import kotlinx.coroutines.flow.Flow

interface AuthorRepository {

    /**
     * Returns a flow containing the list of authors associated with all books in the database.
     */
    fun authors(): Flow<List<AuthorInfo>>

    /**
     * Returns a flow containing all books associated with a specific author
     */
    fun booksByAuthor(authorId: AuthorInfoId): Flow<List<BookInfo>>

    suspend fun upsertAuthor(author: AuthorInfo)

    suspend fun deleteAuthor(authorId: AuthorInfoId)

    suspend fun addAuthorToBook(bookId: BookInfoId, author: AuthorInfo)

    suspend fun removeAuthorFromBook(bookId: BookInfoId, authorId: AuthorInfoId)

}