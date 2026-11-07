package com.kmp.written.domain.models

import androidx.compose.runtime.Immutable
import com.kmp.written.data.database.entities.Author

@Immutable
data class AuthorInfo(
    val id: AuthorInfoId,
    val name: String
)

fun Author.toDomain() = AuthorInfo(id, name)
fun AuthorInfo.toEntity() = Author(id, name)