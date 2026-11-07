package com.kmp.written.data.database.entities

import androidx.compose.runtime.Immutable
import androidx.room3.Embedded
import androidx.room3.Ignore
import androidx.room3.Junction
import androidx.room3.Relation

@Immutable
class ChapterToBook {
    @Embedded
    lateinit var chapter: Chapter

    @Relation(parentColumns = ["bookInfoId"], entityColumns = ["id"])
    lateinit var books: List<Book>

    @Relation(
        parentColumns = ["bookInfoId"],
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
        entityColumns = ["chapterId"]
    )
    var progressList: List<ChapterProgress> = emptyList()

    @get:Ignore
    val progress: ChapterProgress?
        get() = progressList.firstOrNull()

    @get:Ignore
    val book: Book
        get() = books[0]

    /**
     * Allow consumers to destructure this class
     */
    operator fun component1() = chapter
    operator fun component2() = book

    override fun equals(other: Any?): Boolean = when {
        other === this -> true
        other is ChapterToBook -> chapter == other.chapter && books == other.books
        else -> false
    }

    override fun hashCode(): Int = 31 * chapter.hashCode() + books.hashCode()
}
