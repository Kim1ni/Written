package com.kmp.written.data.impl.repositories

import com.kmp.written.data.database.daos.TagDao
import com.kmp.written.data.database.entities.BookTagCrossRef
import com.kmp.written.domain.models.BookInfo
import com.kmp.written.domain.models.TagInfo
import com.kmp.written.domain.models.TagInfoId
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.toDomain
import com.kmp.written.domain.models.toEntity
import com.kmp.written.domain.repositories.TagRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TagRepositoryImpl(
    private val tagDao: TagDao
) : TagRepository {

    override fun tags(): Flow<List<TagInfo>> {
        return tagDao.tags().map { list -> list.map { it.toDomain() } }
    }

    override fun booksByTag(tagId: TagInfoId): Flow<List<BookInfo>> {
        return tagDao.booksByTag(tagId).map { list -> list.map { it.toDomain() } }
    }

    override suspend fun upsertTag(tag: TagInfo) {
        tagDao.upsertTag(tag.toEntity())
    }

    override suspend fun deleteTag(tagId: TagInfoId) {
        tagDao.deleteTag(tagId)
    }

    override suspend fun addTagToBook(bookId: BookInfoId, tag: TagInfo) {
        val name = tag.name.trim()
        if (name.isBlank()) return
        val existing = tagDao.tagByName(name)
        val tagToUse = if (existing != null) {
            existing
        } else {
            tagDao.upsertTag(tag.toEntity())
            tag.toEntity()
        }
        tagDao.addTagToBook(BookTagCrossRef(bookId = bookId, tagId = tagToUse.id))
    }

    override suspend fun removeTagFromBook(bookId: BookInfoId, tagId: TagInfoId) {
        tagDao.removeTagFromBook(bookId, tagId)
    }
}
