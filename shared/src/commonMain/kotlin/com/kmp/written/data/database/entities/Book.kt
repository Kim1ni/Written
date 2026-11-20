package com.kmp.written.data.database.entities

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.kmp.written.domain.models.BookFormat
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.ChapterInfoId
import kotlin.time.Instant

@Entity(
    tableName = "books",
    indices = [
        Index(
            value = ["bookFilePath"],
            unique = true
        )
    ]
)
data class Book(
    @PrimaryKey val id: BookInfoId,
    val title: String,
    val bookFilePath: String,
    val coverFilePath: String,
    val format: BookFormat,
    val pageCount: Int,
    val language: String,
    val importedAt: Instant,
    val lastPlayedAt: Instant? = null,
    val lastPlayedChapterId: ChapterInfoId? = null,
    val isFavorite: Boolean = false
)