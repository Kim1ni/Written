package com.kmp.written.domain.models

import androidx.compose.runtime.Immutable
import com.kmp.written.data.database.entities.BookWithDetails
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Immutable
data class BookInfo(
    val id: BookInfoId,
    val title: String,
    val bookFilePath: String,
    val coverFilePath: String,
    val authors: List<AuthorInfo>,
    val tags: List<TagInfo>,
    val format: BookFormat,
    val pageCount: Int,
    val language: String,
    val importedAt: Instant,
    val lastPlayedAt: Instant? = null,
    val lastPlayedChapter: ChapterInfo? = null,
    val isFavorite: Boolean = false
)

@Serializable
@SerialName("BookFormat")
enum class BookFormat(val value: String) {
    EPUB("epub"),
    PDF("pdf"), // Add the more, the later
}

fun BookWithDetails.toDomain(): BookInfo = BookInfo(
    id = book.id,
    title = book.title,
    bookFilePath = book.bookFilePath,
    coverFilePath = book.coverFilePath,
    authors = authors.map { it.toDomain() },
    tags = tags.map { it.toDomain() },
    format = book.format,
    pageCount = book.pageCount,
    language = book.language,
    importedAt = book.importedAt,
    lastPlayedAt = book.lastPlayedAt,
    lastPlayedChapter = lastPlayedChapterWithProgress?.toChapterInfo(),
    isFavorite = book.isFavorite
)
