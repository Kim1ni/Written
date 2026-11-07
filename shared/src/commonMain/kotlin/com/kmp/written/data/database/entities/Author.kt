package com.kmp.written.data.database.entities

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.kmp.written.domain.models.AuthorInfoId

@Entity("authors")
data class Author(
    @PrimaryKey val id: AuthorInfoId,
    val name: String
)