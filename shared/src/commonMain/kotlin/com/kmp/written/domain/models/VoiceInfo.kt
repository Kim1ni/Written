package com.kmp.written.domain.models

import androidx.compose.runtime.Immutable
import com.kmp.written.data.database.entities.Voice

@Immutable
data class VoiceInfo(
    val id: VoiceInfoId,
    val name: String,
    val description: String,
    val modelUrl: String,
    val configUrl: String,
    val modelFilePath: String = "",
    val configFilePath: String = "",
    val downloadedBytes: Long = 0L,
    val totalDownloadableBytes: Long = 0L
) {
    val remainingDownloadBytes: Long
        get() = totalDownloadableBytes - downloadedBytes

    val progress: Float
        get() = if (totalDownloadableBytes > 0L) {
            (downloadedBytes.toFloat() / totalDownloadableBytes.toFloat()).coerceIn(0f, 1f)
        } else 0f

    fun downloadStarted(): Boolean = downloadedBytes > 0L
    fun downloadFinished(): Boolean = downloadedBytes == totalDownloadableBytes && downloadedBytes > 0L
}

fun Voice.toDomain() = VoiceInfo(
    id = id,
    name = name,
    description = description,
    modelUrl = modelUrl,
    configUrl = configUrl,
    modelFilePath = modelFilePath,
    configFilePath = configFilePath,
    downloadedBytes = downloadedBytes,
    totalDownloadableBytes = totalDownloadableBytes
)

fun VoiceInfo.toEntity() = Voice(
    id = id,
    name = name,
    description = description,
    modelUrl = modelUrl,
    configUrl = configUrl,
    modelFilePath = modelFilePath,
    configFilePath = configFilePath,
    downloadedBytes = downloadedBytes,
    totalDownloadableBytes = totalDownloadableBytes
)
