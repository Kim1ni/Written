package com.kmp.written.data.database.entities

import androidx.compose.runtime.Immutable
import androidx.room3.Embedded
import androidx.room3.Junction
import androidx.room3.Relation
import com.kmp.written.domain.models.CollectionInfo
import com.kmp.written.domain.models.toDomain

@Immutable
class CollectionWithBooks {
    @Embedded
    lateinit var collection: CollectionEntity

    @Relation(
        entity = Book::class,
        parentColumns = ["id"],
        entityColumns = ["id"],
        associateBy = Junction(
            CollectionBookCrossRef::class,
            parentColumns = ["collectionId"],
            entityColumns = ["bookId"]
        )
    )
    var books: List<BookWithDetails> = emptyList()
}

fun CollectionWithBooks.toDomain(): CollectionInfo = CollectionInfo(
    id = collection.id,
    name = collection.name,
    description = collection.description,
    createdAt = collection.createdAt,
    books = books.map { it.toDomain() }
)
