package com.kmp.written.domain.models

import androidx.compose.runtime.Immutable
import com.kmp.written.data.database.entities.Tag

@Immutable
data class TagInfo(
    val id: TagInfoId,
    val name: String
)

fun Tag.toDomain() = TagInfo(id, name)
fun TagInfo.toEntity() = Tag(id, name)