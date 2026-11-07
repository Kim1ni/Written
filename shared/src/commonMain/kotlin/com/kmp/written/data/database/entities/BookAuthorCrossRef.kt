package com.kmp.written.data.database.entities

import androidx.room3.*
import com.kmp.written.domain.models.AuthorInfoId
import com.kmp.written.domain.models.BookInfoId

@Entity(
    tableName = "book_authors",
    primaryKeys = ["bookId", "authorId"],
    foreignKeys = [
        ForeignKey(
            entity = Book::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Author::class,
            parentColumns = ["id"],
            childColumns = ["authorId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("bookId"),
        Index("authorId")
    ]
)
data class BookAuthorCrossRef(
    val bookId: BookInfoId,
    val authorId: AuthorInfoId
)