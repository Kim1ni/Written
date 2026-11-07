package com.kmp.written.data.database.entities

import androidx.compose.runtime.Immutable
import androidx.room3.Embedded
import androidx.room3.Relation

@Immutable
class ChapterWithProgress {
    @Embedded
    lateinit var chapter: Chapter

    @Relation(
        entity = ChapterProgress::class,
        parentColumns = ["id"],
        entityColumns = ["chapterId"]
    )
    var progress: ChapterProgress? = null
}
