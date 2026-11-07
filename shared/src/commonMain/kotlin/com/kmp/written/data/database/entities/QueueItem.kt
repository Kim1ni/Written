package com.kmp.written.data.database.entities

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.kmp.written.domain.models.ChapterInfoId

@Entity(
    tableName = "queue_items",
    foreignKeys = [
        ForeignKey(
            entity = Chapter::class,
            parentColumns = ["id"],
            childColumns = ["chapterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("chapterId")
    ]
)
data class QueueItem(
    @PrimaryKey val position: Int, // Position in queue
    val chapterId: ChapterInfoId,
    val isCurrent: Boolean = false
)
