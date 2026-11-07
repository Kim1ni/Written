package com.kmp.written.data.database.entities

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.kmp.written.domain.models.TagInfoId

@Entity("tags")
data class Tag(
    @PrimaryKey val id: TagInfoId,
    val name: String
)