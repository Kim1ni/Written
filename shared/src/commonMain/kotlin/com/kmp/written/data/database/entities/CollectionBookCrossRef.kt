package com.kmp.written.data.database.entities

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.CollectionInfoId
import kotlin.time.Instant

@Entity(
    tableName = "collection_books",
    primaryKeys = ["collectionId", "bookId"],
    foreignKeys = [
        ForeignKey(
            entity = CollectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["collectionId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Book::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("collectionId"),
        Index("bookId")
    ]
)
data class CollectionBookCrossRef(
    val collectionId: CollectionInfoId,
    val bookId: BookInfoId,
    val addedAt: Instant
)
