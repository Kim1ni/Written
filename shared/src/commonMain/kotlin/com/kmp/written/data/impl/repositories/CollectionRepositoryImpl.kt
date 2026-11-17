package com.kmp.written.data.impl.repositories

import com.kmp.written.data.database.daos.CollectionDao
import com.kmp.written.data.database.entities.CollectionBookCrossRef
import com.kmp.written.data.database.entities.CollectionEntity
import com.kmp.written.data.database.entities.toDomain
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.CollectionInfo
import com.kmp.written.domain.models.CollectionInfoId
import com.kmp.written.domain.repositories.CollectionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

class CollectionRepositoryImpl(
    private val collectionDao: CollectionDao
) : CollectionRepository {

    override fun collections(): Flow<List<CollectionInfo>> {
        return collectionDao.collections().map { list -> list.map { it.toDomain() } }
    }

    override fun collection(id: CollectionInfoId): Flow<CollectionInfo?> {
        return collectionDao.collection(id).map { it?.toDomain() }
    }

    override suspend fun createCollection(
        name: String,
        description: String,
        initialBookIds: List<BookInfoId>
    ): CollectionInfoId {
        val id = CollectionInfoId.generate()
        val now = Clock.System.now()

        collectionDao.upsertCollection(
            CollectionEntity(
                id = id,
                name = name,
                description = description,
                createdAt = now
            )
        )

        initialBookIds.forEach { bookId ->
            collectionDao.addBookToCollection(
                CollectionBookCrossRef(
                    collectionId = id,
                    bookId = bookId,
                    addedAt = now
                )
            )
        }

        return id
    }

    override suspend fun addBookToCollection(collectionId: CollectionInfoId, bookId: BookInfoId) {
        collectionDao.addBookToCollection(
            CollectionBookCrossRef(
                collectionId = collectionId,
                bookId = bookId,
                addedAt = Clock.System.now()
            )
        )
    }

    override suspend fun removeBookFromCollection(collectionId: CollectionInfoId, bookId: BookInfoId) {
        collectionDao.removeBookFromCollection(collectionId, bookId)
    }

    override suspend fun deleteCollection(collectionId: CollectionInfoId) {
        collectionDao.deleteCollection(collectionId)
    }
}
