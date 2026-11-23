package com.kmp.written.data.database.daos

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import com.kmp.written.data.database.entities.Chapter
import com.kmp.written.data.database.entities.ChapterContent
import com.kmp.written.data.database.entities.ChapterProgress
import com.kmp.written.data.database.entities.ChapterWithProgress
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.ChapterInfoId
import kotlinx.coroutines.flow.Flow
import kotlin.time.Duration

@Dao
abstract class ChapterDao {

    @Transaction
    @Query("""
        SELECT * 
        FROM chapters 
        WHERE id = :id
    """)
    abstract fun chapter(id: ChapterInfoId): Flow<ChapterWithProgress?>

    @Transaction
    @Query("""
        SELECT * 
        FROM chapters 
        WHERE bookInfoId = :bookId 
        ORDER BY `index` ASC
    """)
    abstract fun chaptersInBook(bookId: BookInfoId): Flow<List<ChapterWithProgress>>

    @Transaction
    @Query("""
        SELECT * 
        FROM chapters 
        WHERE bookInfoId = :bookId 
        AND `index` >= :fromIndex 
        ORDER BY `index` ASC
    """)
    abstract suspend fun chaptersFrom(bookId: BookInfoId, fromIndex: Int): List<ChapterWithProgress>

    @Query("""
        SELECT content 
        FROM chapter_contents 
        WHERE chapterId = :chapterId
    """)
    abstract suspend fun chapterText(chapterId: ChapterInfoId): String?

    @Upsert
    abstract suspend fun upsertChapterProgress(progress: ChapterProgress)

    @Upsert
    abstract suspend fun upsertChapterContent(content: ChapterContent)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun addChapter(chapter: Chapter)

    @Transaction
    open suspend fun addChapterWithDetails(
        chapter: Chapter,
        text: String,
        sentenceIndex: Int,
        playedDuration: Duration,
        totalDuration: Duration
    ) {
        addChapter(chapter = chapter)
        upsertChapterContent(
            content = ChapterContent(
                chapterId = chapter.id,
                content = text
            )
        )
        upsertChapterProgress(
            progress = ChapterProgress(
                chapterId = chapter.id,
                lastPlayedSentenceIndex = sentenceIndex,
                playedDuration = playedDuration,
                totalDuration = totalDuration
            )
        )
    }

    @Query("""
        DELETE FROM chapters 
        WHERE id = :chapterId
    """)
    abstract suspend fun deleteChapter(chapterId: ChapterInfoId)

    @Query("""
        UPDATE chapters 
        SET isBookmarked = 1 
        WHERE id = :chapterId
    """)
    abstract suspend fun bookmarkChapter(chapterId: ChapterInfoId)

    @Query("""
        UPDATE chapters 
        SET isBookmarked = 0 
        WHERE id = :chapterId
    """)
    abstract suspend fun unbookmarkChapter(chapterId: ChapterInfoId)

    @Query("""
        UPDATE chapters 
        SET isBookmarked = NOT isBookmarked 
        WHERE id = :chapterId
    """)
    abstract suspend fun toggleChapterBookmarked(chapterId: ChapterInfoId)

}