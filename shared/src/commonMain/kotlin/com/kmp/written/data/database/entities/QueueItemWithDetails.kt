package com.kmp.written.data.database.entities

import androidx.compose.runtime.Immutable
import androidx.room3.Embedded
import androidx.room3.Relation
import com.kmp.written.domain.player.models.PlayerChapter
import com.kmp.written.domain.player.models.toPlayerChapter

@Immutable
class QueueItemWithDetails {
    @Embedded
    lateinit var queueItem: QueueItem

    @Relation(
        entity = Chapter::class,
        parentColumns = ["chapterId"],
        entityColumns = ["id"]
    )
    lateinit var chapterToBookList: List<ChapterToBook>

    val chapterToBook: ChapterToBook?
        get() = chapterToBookList.firstOrNull()
}

