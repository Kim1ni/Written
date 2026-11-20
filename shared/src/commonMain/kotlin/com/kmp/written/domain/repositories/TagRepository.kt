package com.kmp.written.domain.repositories

import com.kmp.written.domain.models.BookInfo
import com.kmp.written.domain.models.TagInfo
import com.kmp.written.domain.models.TagInfoId
import com.kmp.written.domain.models.BookInfoId
import kotlinx.coroutines.flow.Flow

interface TagRepository {

    /**
     * Returns a flow containing the list of tags associated with all books in the database.
     */
    fun tags(): Flow<List<TagInfo>>

    /**
     * Returns a flow containing all books associated with a specific tag
     */
    fun booksByTag(tagId: TagInfoId): Flow<List<BookInfo>>

    suspend fun upsertTag(tag: TagInfo)

    suspend fun deleteTag(tagId: TagInfoId)

    suspend fun addTagToBook(bookId: BookInfoId, tag: TagInfo)

    suspend fun removeTagFromBook(bookId: BookInfoId, tagId: TagInfoId)

}