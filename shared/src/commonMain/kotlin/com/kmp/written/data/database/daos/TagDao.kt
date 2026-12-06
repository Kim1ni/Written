package com.kmp.written.data.database.daos

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import com.kmp.written.data.database.entities.BookTagCrossRef
import com.kmp.written.data.database.entities.BookWithDetails
import com.kmp.written.data.database.entities.Tag
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.TagInfoId
import kotlinx.coroutines.flow.Flow

@Dao
abstract class TagDao {

    @Query("""
        SELECT * 
        FROM tags 
        ORDER BY name ASC
    """)
    abstract fun tags(): Flow<List<Tag>>


    @Query("""
        SELECT * 
        FROM tags 
        WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name)) 
        LIMIT 1
    """)
    abstract suspend fun tagByName(name: String): Tag?

    @Transaction
    @Query("""
        SELECT * 
        FROM books 
        INNER JOIN book_tags 
        ON books.id = book_tags.bookId 
        WHERE book_tags.tagId = :tagId
        ORDER BY books.title ASC
    """)
    abstract fun booksByTag(tagId: TagInfoId): Flow<List<BookWithDetails>>

    @Upsert
    abstract suspend fun upsertTag(tag: Tag)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun addTagToBook(crossRef: BookTagCrossRef)

    @Query("""
        DELETE FROM book_tags 
        WHERE bookId = :bookId AND tagId = :tagId
    """)
    abstract suspend fun removeTagFromBook(bookId: BookInfoId, tagId: TagInfoId)

    @Query("""
        DELETE FROM tags
        WHERE id = :tagId
    """)
    abstract suspend fun deleteTag(tagId: TagInfoId)

}