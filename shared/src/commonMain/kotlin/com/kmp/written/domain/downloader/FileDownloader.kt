package com.kmp.written.domain.downloader

import kotlinx.coroutines.flow.Flow

interface FileDownloader {

    /**
     * Downloads a single file from [url] to [destinationPath] as a Flow emitting [DownloadState].
     * Streams to a temporary file (`.tmp`) and atomically renames on completion.
     */
    fun downloadFile(
        url: String,
        destinationPath: String
    ): Flow<DownloadState>

    /**
     * Downloads multiple files atomically into [targetDirectory] as a Flow emitting [DownloadState].
     * If ANY file fails or is cancelled, all temporary files are completely wiped and error is emitted.
     */
    fun downloadFilesAtomic(
        files: List<DownloadSpec>,
        targetDirectory: String
    ): Flow<DownloadState>
}
