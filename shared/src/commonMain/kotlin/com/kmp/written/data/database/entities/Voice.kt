package com.kmp.written.data.database.entities

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.kmp.written.domain.models.VoiceInfoId

@Entity(tableName = "voices")
data class Voice(
    @PrimaryKey val id: VoiceInfoId,
    val name: String,
    val description: String,
    val modelUrl: String,
    val configUrl: String,
    val modelFilePath: String,
    val configFilePath: String,
    val downloadedBytes: Long,
    val totalDownloadableBytes: Long
)
