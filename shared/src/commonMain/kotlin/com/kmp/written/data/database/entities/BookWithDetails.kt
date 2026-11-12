package com.kmp.written.data.database.entities

import androidx.compose.runtime.Immutable
import androidx.room3.Embedded
import androidx.room3.Junction
import androidx.room3.Relation

@Immutable
class BookWithDetails {
    @Embedded
    lateinit var book: Book

    @Relation(
        parentColumns = ["id"],
        entityColumns = ["id"],
        associateBy = Junction(
            BookAuthorCrossRef::class,
            parentColumns = ["bookId"],
            entityColumns = ["authorId"]
        )
    )
    var authors: List<Author> = emptyList()

    @Relation(
        parentColumns = ["id"],
        entityColumns = ["id"],
        associateBy = Junction(
            BookTagCrossRef::class,
            parentColumns = ["bookId"],
            entityColumns = ["tagId"]
        )
    )
    var tags: List<Tag> = emptyList()

    @Relation(
        entity = Chapter::class,
        parentColumns = ["lastPlayedChapterId"],
        entityColumns = ["id"]
    )
    var lastPlayedChapterWithProgress: ChapterWithProgress? = null
}
