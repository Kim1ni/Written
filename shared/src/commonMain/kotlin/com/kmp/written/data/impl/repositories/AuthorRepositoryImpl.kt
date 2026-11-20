package com.kmp.written.data.impl.repositories

import com.kmp.written.data.database.daos.AuthorDao
import com.kmp.written.data.database.entities.BookAuthorCrossRef
import com.kmp.written.domain.models.AuthorInfo
import com.kmp.written.domain.models.AuthorInfoId
import com.kmp.written.domain.models.BookInfo
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.toDomain
import com.kmp.written.domain.models.toEntity
import com.kmp.written.domain.repositories.AuthorRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AuthorRepositoryImpl(
    private val authorDao: AuthorDao
) : AuthorRepository {

    override fun authors(): Flow<List<AuthorInfo>> {
        return authorDao.authors().map { list -> list.map { it.toDomain() } }
    }

    override fun booksByAuthor(authorId: AuthorInfoId): Flow<List<BookInfo>> {
        return authorDao.booksByAuthor(authorId).map { list -> list.map { it.toDomain() } }
    }

    override suspend fun upsertAuthor(author: AuthorInfo) {
        authorDao.upsertAuthor(author.toEntity())
    }

    override suspend fun deleteAuthor(authorId: AuthorInfoId) {
        authorDao.deleteAuthor(authorId)
    }

    override suspend fun addAuthorToBook(bookId: BookInfoId, author: AuthorInfo) {
        val name = author.name.trim()
        if (name.isBlank()) return
        val existing = authorDao.authorByName(name)
        val authorToUse = if (existing != null) {
            existing
        } else {
            authorDao.upsertAuthor(author.toEntity())
            author.toEntity()
        }
        authorDao.addAuthorToBook(BookAuthorCrossRef(bookId = bookId, authorId = authorToUse.id))
    }

    override suspend fun removeAuthorFromBook(bookId: BookInfoId, authorId: AuthorInfoId) {
        authorDao.removeAuthorFromBook(bookId, authorId)
    }
}