package com.kmp.written.data.database.entities

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.ChapterInfoId
import kotlin.time.Duration

@Entity(
    tableName = "chapters",
    foreignKeys = [
        ForeignKey(
            entity = Book::class,
            parentColumns = ["id"],
            childColumns = ["bookInfoId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("bookInfoId")
    ]
)
data class Chapter(
    @PrimaryKey val id: ChapterInfoId,
    val bookInfoId: BookInfoId,
    val sourceStartPage: Int,
    val sourceEndPage: Int,
    val depth: Int,
    val index: Int,
    val title: String,
    val summary: String,
    val duration: Duration,
    val isBookmarked: Boolean
)
