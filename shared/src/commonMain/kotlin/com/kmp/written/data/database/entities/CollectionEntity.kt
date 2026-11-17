package com.kmp.written.data.database.entities

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.kmp.written.domain.models.CollectionInfoId
import kotlin.time.Instant

@Entity(tableName = "collections")
data class CollectionEntity(
    @PrimaryKey val id: CollectionInfoId,
    val name: String,
    val description: String = "",
    val createdAt: Instant
)
