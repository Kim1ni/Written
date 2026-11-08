package com.kmp.written.data.impl.downloader

import co.touchlab.kermit.Logger
import com.kmp.written.domain.downloader.DownloadSpec
import com.kmp.written.domain.downloader.DownloadState
import com.kmp.written.domain.downloader.FileDownloader
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.absolutePath
import io.github.vinceglb.filekit.delete
import io.github.vinceglb.filekit.exists
import io.github.vinceglb.filekit.resolve
import io.github.vinceglb.filekit.sink
import io.github.vinceglb.filekit.size
import io.github.vinceglb.filekit.source
import io.ktor.client.HttpClient
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.ServerResponseException
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.contentLength
import io.ktor.http.isSuccess
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.io.buffered
import java.io.File
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class FileDownloaderImpl(
    private val client: HttpClient
) : FileDownloader {

    private val logger = Logger.withTag("FileDownloaderImpl")

    override fun downloadFile(
        url: String,
        destinationPath: String
    ): Flow<DownloadState> = flow {
        logger.i { "Starting downloadFile -> URL: $url to '$destinationPath'" }
        val destFile = PlatformFile(destinationPath)
        val tempFile = PlatformFile("${destinationPath}.tmp")

        try {
            if (tempFile.exists()) tempFile.delete()
            File(tempFile.absolutePath()).parentFile?.mkdirs()

            emit(DownloadState.Downloading(0.0f, 0L, 0L))

            client.prepareGet(url).execute { response ->
                if (!response.status.isSuccess()) {
                    throw IllegalStateException("HTTP ${response.status.value} ${response.status.description} when downloading $url")
                }
                val contentLength = response.contentLength() ?: -1L
                logger.i { "HTTP GET response received -> contentLength: $contentLength bytes" }

                response.bodyAsChannel().copyTo(tempFile, contentLength) { bytesDownloaded, totalBytes ->
                    val progressFraction = if (totalBytes > 0) bytesDownloaded.toFloat() / totalBytes else 0.0f
                    logger.d { "downloadFile progress -> ${(progressFraction * 100).toInt()}% ($bytesDownloaded / $totalBytes bytes)" }
                    emit(DownloadState.Downloading(progressFraction, bytesDownloaded, totalBytes))
                }
            }

            tempFile.moveAndReplaceTo(destFile)

            if (!destFile.exists() || destFile.size() == 0L) {
                throw IllegalStateException("Downloaded file is missing or empty: ${destFile.absolutePath()}")
            }

            logger.i { "downloadFile completed -> '$destinationPath'" }
            emit(DownloadState.Downloaded(destinationPath))
        } catch (e: CancellationException) {
            logger.w { "downloadFile cancelled -> '$destinationPath'" }
            if (tempFile.exists()) tempFile.delete()
            emit(DownloadState.NotDownloaded)
            throw e
        } catch (e: Exception) {
            val userMsg = e.toUserFriendlyMessage()
            logger.e(e) { "downloadFile failed -> $userMsg" }
            if (tempFile.exists()) tempFile.delete()
            emit(DownloadState.Error(userMsg))
        }
    }

    override fun downloadFilesAtomic(
        files: List<DownloadSpec>,
        targetDirectory: String
    ): Flow<DownloadState> = flow {
        logger.i { "Starting downloadFilesAtomic -> ${files.size} files to '$targetDirectory'" }
        if (files.isEmpty()) return@flow

        val targetDir = PlatformFile(targetDirectory)

        val tempDir = PlatformFile("${targetDirectory}.tmp")
        val totalWeight = files.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(0.001f)

        try {
            if (tempDir.exists()) tempDir.delete(recursively = true)

            emit(DownloadState.Downloading(0.0f, 0L, 0L))

            var accumulatedProgressWeight = 0.0f

            for ((index, spec) in files.withIndex()) {
                logger.i { "Downloading file ${index + 1}/${files.size} -> ${spec.relativeFileName} from ${spec.url}" }
                val tempOutputFile = tempDir.resolve("${spec.relativeFileName}.tmp")
                File(tempOutputFile.absolutePath()).parentFile?.mkdirs()

                client.prepareGet(spec.url).execute { response ->
                    if (!response.status.isSuccess()) {
                        throw IllegalStateException("HTTP ${response.status.value} ${response.status.description} when downloading ${spec.url}")
                    }
                    val contentLength = response.contentLength() ?: -1L

                    response.bodyAsChannel().copyTo(tempOutputFile, contentLength) { bytesDownloaded, totalBytes ->
                        val fileFraction = if (totalBytes > 0) bytesDownloaded.toFloat() / totalBytes else 0.0f
                        val currentWeightProgress = (fileFraction * spec.weight) / totalWeight
                        val overallProgress = ((accumulatedProgressWeight / totalWeight) + currentWeightProgress).coerceIn(0.0f, 1.0f)

                        logger.d { "downloadFilesAtomic progress -> ${(overallProgress * 100).toInt()}% (${spec.relativeFileName}: $bytesDownloaded / $totalBytes bytes)" }
                        emit(DownloadState.Downloading(overallProgress, bytesDownloaded, totalBytes))
                    }
                }

                accumulatedProgressWeight += spec.weight
                val finalFile = tempDir.resolve(spec.relativeFileName)
                tempOutputFile.moveAndReplaceTo(finalFile)

                if (!finalFile.exists() || finalFile.size() == 0L) {
                    throw IllegalStateException("Downloaded spec file '${spec.relativeFileName}' is missing or empty.")
                }
                logger.i { "File ${spec.relativeFileName} completed." }
            }

            moveDirectoryAndReplace(tempDir, targetDir)

            for (spec in files) {
                val checkFile = targetDir.resolve(spec.relativeFileName)
                if (!checkFile.exists() || checkFile.size() == 0L) {
                    error { "Final downloaded file is missing or empty: ${checkFile.absolutePath()}" }
                }
            }

            logger.i { "downloadFilesAtomic completed -> '$targetDirectory'" }
            emit(DownloadState.Downloaded(targetDirectory))

        } catch (e: CancellationException) {
            logger.w { "downloadFilesAtomic cancelled -> '$targetDirectory'" }
            if (tempDir.exists()) tempDir.delete(recursively = true)
            emit(DownloadState.NotDownloaded)
            throw e
        } catch (e: Exception) {
            val userMsg = e.toUserFriendlyMessage()
            logger.e(e) { "downloadFilesAtomic failed -> $userMsg" }
            if (tempDir.exists()) tempDir.delete(recursively = true)
            emit(DownloadState.Error(userMsg))
        }
    }

    private suspend fun ByteReadChannel.copyTo(
        file: PlatformFile,
        contentLength: Long,
        onProgress: suspend (bytesDownloaded: Long, totalBytes: Long) -> Unit
    ) {
        val sink = file.sink().buffered()
        sink.use { sink ->
            val buffer = ByteArray(8192)
            var totalRead = 0L
            while (!isClosedForRead) {
                val read = readAvailable(buffer, 0, buffer.size)
                if (read > 0) {
                    sink.write(buffer, 0, read)
                    totalRead += read
                    onProgress(totalRead, contentLength)
                }
            }
            sink.flush()
        }
    }

    private suspend fun PlatformFile.moveAndReplaceTo(destination: PlatformFile) {
        if (destination.exists()) destination.delete()
        val sourceBuffered = this.source().buffered()
        val destBuffered = destination.sink().buffered()
        try {
            val buffer = ByteArray(8192)
            while (true) {
                val read = sourceBuffered.readAtMostTo(buffer, 0, buffer.size)
                if (read <= 0) break
                destBuffered.write(buffer, 0, read)
            }
            destBuffered.flush()
        } finally {
            sourceBuffered.close()
            destBuffered.close()
        }
        this.delete()
    }

    private suspend fun moveDirectoryAndReplace(sourceDir: PlatformFile, targetDir: PlatformFile) {
        if (targetDir.exists()) {
            targetDir.delete(recursively = true)
        }
        val javaSource = File(sourceDir.absolutePath())
        val javaTarget = File(targetDir.absolutePath())
        val moved = javaSource.renameTo(javaTarget)
        if (!moved) {
            javaSource.copyRecursively(javaTarget, overwrite = true)
            javaSource.deleteRecursively()
        }
    }

    private fun Throwable.toUserFriendlyMessage(): String {
        val msg = message ?: ""
        return when {
            this is UnknownHostException ||
            this is ConnectException ||
            msg.contains("UnknownHost", ignoreCase = true) ||
            msg.contains("ConnectException", ignoreCase = true) ||
            msg.contains("Failed to connect", ignoreCase = true) -> {
                "No internet connection. Please check your network and try again."
            }
            this is SocketTimeoutException ||
            this is HttpRequestTimeoutException ||
            msg.contains("timeout", ignoreCase = true) -> {
                "Connection timed out. Please check your internet connection."
            }
            this is ClientRequestException -> {
                "Resource not found on server (HTTP ${response.status.value})."
            }
            this is ServerResponseException -> {
                "Server error occurred (HTTP ${response.status.value}). Please try again later."
            }
            else -> {
                "Network error: ${msg.ifBlank { "Unable to complete request." }}"
            }
        }
    }
}
