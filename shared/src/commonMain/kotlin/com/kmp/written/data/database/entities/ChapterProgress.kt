package com.kmp.written.data.database.entities

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.PrimaryKey
import com.kmp.written.domain.models.ChapterInfoId
import kotlin.time.Duration

@Entity(
    tableName = "chapter_progress",
    foreignKeys = [
        ForeignKey(
            entity = Chapter::class,
            parentColumns = ["id"],
            childColumns = ["chapterId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ChapterProgress(
    @PrimaryKey val chapterId: ChapterInfoId,
    val lastPlayedSentenceIndex: Int = 0,
    val playedDuration: Duration = Duration.ZERO,
    val totalDuration: Duration = Duration.ZERO
)