package com.kmp.written.domain.downloader

data class DownloadSpec(
    val url: String,
    val relativeFileName: String,
    val weight: Float = 1.0f
)

sealed interface DownloadState {
    data object NotDownloaded : DownloadState
    data class Downloading(
        val progress: Float,
        val bytesDownloaded: Long,
        val totalDownloadableBytes: Long
    ) : DownloadState
    data class Downloaded(
        val destinationPath: String
    ) : DownloadState
    data class Error(
        val message: String
    ) : DownloadState
}
