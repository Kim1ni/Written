package com.kmp.written.data.database.entities

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.kmp.written.domain.models.AuthorInfoId

@Entity(
    tableName = "authors",
    indices = [
        Index(
            value = ["name"],
            unique = true
        )
    ]
)
data class Author(
    @PrimaryKey val id: AuthorInfoId,
    val name: String
)