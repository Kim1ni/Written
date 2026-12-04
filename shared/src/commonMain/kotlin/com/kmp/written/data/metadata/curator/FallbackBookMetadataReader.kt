package com.kmp.written.data.metadata.curator

import co.touchlab.kermit.Logger
import com.kmp.written.domain.metadata.BookMetadata
import com.kmp.written.domain.metadata.BookMetadataReader
import com.kmp.written.domain.metadata.FallbackMetadataExtractionProgress
import com.kmp.written.domain.metadata.MetadataExtractionProgress
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.ChapterInfo
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.absolutePath
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.merge

/**
 * An import must never die because an LLM was offline, rate-limited, unconfigured (empty API key) or slow.
 * Wraps the curator (primary) and the deterministic reader (fallback).
 *
 * If the primary fails for a file, it is not retried for the same file: `getBookMetadata` and `getBookChapters`
 * are separate calls, and without this a failing curator would burn its whole timeout twice per import.
 */
class FallbackBookMetadataReader(
    private val primary: BookMetadataReader,
    private val fallback: BookMetadataReader,
) : BookMetadataReader {

    private val logger = Logger.withTag("FallbackBookMetadataReader")
    private var failedPath: String? = null

    private val _progress = MutableSharedFlow<MetadataExtractionProgress>(extraBufferCapacity = 64)
    override val progress: Flow<MetadataExtractionProgress> = merge(
        _progress.asSharedFlow(),
        primary.progress,
        fallback.progress
    )

    override suspend fun getBookMetadata(bookId: BookInfoId, file: PlatformFile): BookMetadata =
        attempt(file, { primary.getBookMetadata(bookId, file) }, { fallback.getBookMetadata(bookId, file) })

    override suspend fun getBookChapters(bookId: BookInfoId, file: PlatformFile): List<ChapterInfo> =
        attempt(file, { primary.getBookChapters(bookId, file) }, { fallback.getBookChapters(bookId, file) })

    private suspend fun <T> attempt(file: PlatformFile, usePrimary: suspend () -> T, useFallback: suspend () -> T): T {
        val path = file.absolutePath()
        if (failedPath != path) {
            try {
                return usePrimary()
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                logger.e(t) { "Curator failed for $path, using the deterministic reader instead." }
                failedPath = path
                _progress.emit(FallbackMetadataExtractionProgress.FellbackToManual)
            }
        }
        return useFallback()
    }
}
