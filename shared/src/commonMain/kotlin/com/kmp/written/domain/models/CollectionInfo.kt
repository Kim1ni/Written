package com.kmp.written.domain.models

import androidx.compose.runtime.Immutable
import com.kmp.written.data.database.entities.CollectionWithBooks
import kotlin.time.Clock
import kotlin.time.Instant

@Immutable
data class CollectionInfo(
    val id: CollectionInfoId,
    val name: String,
    val description: String = "",
    val createdAt: Instant = Clock.System.now(),
    val books: List<BookInfo> = emptyList()
)


fun CollectionWithBooks.toDomain(): CollectionInfo = CollectionInfo(
    id = collection.id,
    name = collection.name,
    description = collection.description,
    createdAt = collection.createdAt,
    books = books.map { it.toDomain() }
)
