package com.kmp.written.domain.repositories

import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.ChapterInfo
import com.kmp.written.domain.models.ChapterInfoId
import kotlinx.coroutines.flow.Flow

interface ChapterRepository {

    /**
     * Returns a flow containing the episode given the [chapterId]
     */
    fun chapter(chapterId: ChapterInfoId): Flow<ChapterInfo?>

    /**
     * Returns a flow containing the list of chapters associated with the book with the
     * given [bookId]
     */
    fun chaptersInBook(bookId: BookInfoId): Flow<List<ChapterInfo>>

    /**
     * Retrieves all chapters for a book starting from a given index
     */
    suspend fun chaptersFrom(bookId: BookInfoId, fromIndex: Int): List<ChapterInfo>

    /**
     * Returns the entirety of text of the chapter with the given [chapterId]
     */
    suspend fun chapterText(chapterId: ChapterInfoId): String

    /**
     * Updates the chapters progress based on:
     * @param chapterId The ID of the chapter whose progress is being tracked and updated
     * @param sentenceIndex The index of the last played sentence in the chapter
     * @param positionMs The last calculated time elapsed as positionMs
     * @param totalMs The total duration of the chapter calculated by playback
     */
    suspend fun upsertChapterProgress(chapterId: ChapterInfoId, sentenceIndex: Int, positionMs: Long, totalMs: Long)

    suspend fun addChapter(chapter: ChapterInfo)

    suspend fun addChapters(chapters: Collection<ChapterInfo>)

    /**
     * You know what this does bro
     */
    suspend fun deleteChapter(chapter: ChapterInfo)

    suspend fun bookmarkChapter(chapterId: ChapterInfoId)

    suspend fun unbookmarkChapter(chapterId: ChapterInfoId)

    suspend fun toggleChapterBookmarked(chapterId: ChapterInfoId)

}