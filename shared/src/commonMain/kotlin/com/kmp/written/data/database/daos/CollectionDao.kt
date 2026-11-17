package com.kmp.written.data.database.daos

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import com.kmp.written.data.database.entities.CollectionBookCrossRef
import com.kmp.written.data.database.entities.CollectionEntity
import com.kmp.written.data.database.entities.CollectionWithBooks
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.CollectionInfoId
import kotlinx.coroutines.flow.Flow

@Dao
abstract class CollectionDao {

    @Transaction
    @Query("""
        SELECT * 
        FROM collections 
        ORDER BY createdAt DESC
    """)
    abstract fun collections(): Flow<List<CollectionWithBooks>>

    @Transaction
    @Query("""
        SELECT * 
        FROM collections 
        WHERE id = :id 
        LIMIT 1
    """)
    abstract fun collection(id: CollectionInfoId): Flow<CollectionWithBooks?>

    @Upsert
    abstract suspend fun upsertCollection(collection: CollectionEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun addBookToCollection(crossRef: CollectionBookCrossRef)

    @Query("""
        DELETE FROM collection_books 
        WHERE collectionId = :collectionId AND bookId = :bookId
    """)
    abstract suspend fun removeBookFromCollection(collectionId: CollectionInfoId, bookId: BookInfoId)

    @Query("""
        DELETE FROM collections 
        WHERE id = :collectionId
    """)
    abstract suspend fun deleteCollection(collectionId: CollectionInfoId)
}
