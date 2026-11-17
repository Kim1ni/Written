package com.kmp.written.domain.repositories

import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.CollectionInfo
import com.kmp.written.domain.models.CollectionInfoId
import kotlinx.coroutines.flow.Flow

interface CollectionRepository {

    fun collections(): Flow<List<CollectionInfo>>

    fun collection(id: CollectionInfoId): Flow<CollectionInfo?>

    suspend fun createCollection(
        name: String,
        description: String = "",
        initialBookIds: List<BookInfoId> = emptyList()
    ): CollectionInfoId

    suspend fun addBookToCollection(collectionId: CollectionInfoId, bookId: BookInfoId)

    suspend fun removeBookFromCollection(collectionId: CollectionInfoId, bookId: BookInfoId)

    suspend fun deleteCollection(collectionId: CollectionInfoId)
}
