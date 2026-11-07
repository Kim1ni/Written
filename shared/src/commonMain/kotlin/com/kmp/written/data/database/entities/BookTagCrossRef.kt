package com.kmp.written.data.database.entities

import androidx.room3.*
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.TagInfoId

@Entity(
    tableName = "book_tags",
    primaryKeys = ["bookId", "tagId"],
    foreignKeys = [
        ForeignKey(
            entity = Book::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Tag::class,
            parentColumns = ["id"],
            childColumns = ["tagId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("bookId"),
        Index("tagId")
    ]
)
data class BookTagCrossRef(
    val bookId: BookInfoId,
    val tagId: TagInfoId
)