package com.kmp.written.data.impl.repositories

import com.kmp.written.data.database.daos.AuthorDao
import com.kmp.written.domain.models.AuthorInfo
import com.kmp.written.domain.models.AuthorInfoId
import com.kmp.written.domain.models.BookInfo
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
}