package com.kmp.written.domain.player.models

import androidx.compose.runtime.Immutable
import com.kmp.written.data.database.entities.ChapterToBook
import com.kmp.written.data.database.entities.QueueItemWithDetails
import com.kmp.written.domain.models.BookInfo
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.ChapterInfo
import com.kmp.written.domain.models.ChapterInfoId
import kotlin.time.Duration

/**
 * Modelled for queue management and player engagement
 */
@Immutable
data class PlayerChapter(
    val uid: ChapterInfoId,
    val bookId: BookInfoId,
    val index: Int = 0,
    val title: String = "",
    val summary: String = "",
    val duration: Duration? = null,
    val playedDuration: Duration = Duration.ZERO,
    val bookName: String = "",
    val bookAuthors: List<String> = emptyList(),
    val bookCoverFilePath: String = ""
) {
    constructor(bookInfo: BookInfo, chapterInfo: ChapterInfo) : this(
        uid = chapterInfo.id,
        index = chapterInfo.index,
        title = chapterInfo.title,
        summary = chapterInfo.summary,
        duration = chapterInfo.totalDuration,
        playedDuration = chapterInfo.playedDuration,
        bookId = bookInfo.id,
        bookName = bookInfo.title,
        bookAuthors = bookInfo.authors.map { it.name },
        bookCoverFilePath = bookInfo.coverFilePath
    )
}

fun ChapterToBook.toPlayerChapter(): PlayerChapter = PlayerChapter(
    uid = chapter.id,
    index = chapter.index,
    title = chapter.title,
    summary = chapter.summary,
    duration = chapter.duration,
    playedDuration = progress?.playedDuration ?: Duration.ZERO,
    bookId = book.id,
    bookName = book.title,
    bookAuthors = authors.map { it.name },
    bookCoverFilePath = book.coverFilePath
)

// The parent just gives what it knows about the book
fun ChapterInfo.toPlayerChapter(parent: PlayerChapter): PlayerChapter = PlayerChapter(
    uid = id,
    bookId = parent.bookId,
    index = index,
    title = title,
    summary = summary,
    duration = totalDuration,
    playedDuration = playedDuration,
    bookName = parent.bookName,
    bookAuthors = parent.bookAuthors,
    bookCoverFilePath = parent.bookCoverFilePath
)

fun QueueItemWithDetails.toPlayerChapter(): PlayerChapter? {
    return chapterToBook?.toPlayerChapter()
}
