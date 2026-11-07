package com.kmp.written.data.database.entities

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.PrimaryKey
import com.kmp.written.domain.models.ChapterInfoId

@Entity(
    tableName = "chapter_contents",
    foreignKeys = [
        ForeignKey(
            entity = Chapter::class,
            parentColumns = ["id"],
            childColumns = ["chapterId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ChapterContent(
    @PrimaryKey val chapterId: ChapterInfoId,
    val content: String
)
