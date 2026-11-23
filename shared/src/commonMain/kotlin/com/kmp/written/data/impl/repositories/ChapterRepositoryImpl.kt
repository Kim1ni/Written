package com.kmp.written.data.impl.repositories

import com.kmp.written.data.database.daos.ChapterDao
import com.kmp.written.data.database.entities.Chapter
import com.kmp.written.data.database.entities.ChapterProgress
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.ChapterInfo
import com.kmp.written.domain.models.ChapterInfoId
import com.kmp.written.domain.models.toChapterInfo
import com.kmp.written.domain.repositories.ChapterRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Duration.Companion.milliseconds

class ChapterRepositoryImpl(
    private val chapterDao: ChapterDao
) : ChapterRepository {

    override fun chapter(chapterId: ChapterInfoId): Flow<ChapterInfo?> {
        return chapterDao.chapter(chapterId).map { it?.toChapterInfo() }
    }

    override fun chaptersInBook(bookId: BookInfoId): Flow<List<ChapterInfo>> {
        return chapterDao.chaptersInBook(bookId)
            .map { list -> list.map { chapterWithProgress -> chapterWithProgress.toChapterInfo() } }
    }

    override suspend fun chaptersFrom(
        bookId: BookInfoId,
        fromIndex: Int
    ): List<ChapterInfo> {
        return chapterDao.chaptersFrom(bookId, fromIndex).map { it.toChapterInfo() }
    }

    override suspend fun chapterText(chapterId: ChapterInfoId): String {
        return chapterDao.chapterText(chapterId) ?: ""
    }

    override suspend fun upsertChapterProgress(
        chapterId: ChapterInfoId,
        sentenceIndex: Int,
        positionMs: Long,
        totalMs: Long
    ) {
        chapterDao.upsertChapterProgress(
            ChapterProgress(
                chapterId = chapterId,
                lastPlayedSentenceIndex = sentenceIndex,
                playedDuration = positionMs.milliseconds,
                totalDuration = totalMs.milliseconds
            )
        )
    }

    override suspend fun addChapter(chapter: ChapterInfo) {
        chapterDao.addChapterWithDetails(
            chapter = Chapter(
                id = chapter.id,
                bookInfoId = chapter.bookInfoId,
                sourceStartPage = chapter.sourceStartPage,
                sourceEndPage = chapter.sourceEndPage,
                depth = chapter.depth,
                index = chapter.index,
                title = chapter.title,
                summary = chapter.summary,
                duration = chapter.totalDuration,
                isBookmarked = chapter.isBookmarked
            ),
            text = chapter.content,
            sentenceIndex = chapter.lastPlayedSentenceIndex,
            playedDuration = chapter.playedDuration,
            totalDuration = chapter.totalDuration
        )
    }

    override suspend fun addChapters(chapters: Collection<ChapterInfo>) {
        chapters.forEach { chapter ->
            addChapter(chapter)
        }
    }

    override suspend fun deleteChapter(chapter: ChapterInfo) {
        chapterDao.deleteChapter(chapter.id)
    }

    override suspend fun bookmarkChapter(chapterId: ChapterInfoId) {
        chapterDao.bookmarkChapter(chapterId)
    }

    override suspend fun unbookmarkChapter(chapterId: ChapterInfoId) {
        chapterDao.unbookmarkChapter(chapterId)
    }

    override suspend fun toggleChapterBookmarked(chapterId: ChapterInfoId) {
        chapterDao.toggleChapterBookmarked(chapterId)
    }
}
