package com.kmp.written.data.metadata

import co.touchlab.kermit.Logger
import com.kmp.written.data.metadata.exp.DocumentState
import com.kmp.written.domain.metadata.BookMetadata
import com.kmp.written.domain.metadata.BookMetadataReader
import com.kmp.written.domain.metadata.ManualMetadataExtractionProgress
import com.kmp.written.domain.metadata.MetadataExtractionProgress
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.ChapterInfo
import com.kmp.written.domain.models.ChapterInfoId
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.absolutePath
import io.github.vinceglb.filekit.name
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlin.time.Duration

class ManualBookMetadataReaderImpl : BookMetadataReader {

    private val logger = Logger.withTag("ManualBookMetadataReaderImpl")

    private val _progress = MutableSharedFlow<MetadataExtractionProgress>(extraBufferCapacity = 64)
    override val progress: Flow<MetadataExtractionProgress> = _progress.asSharedFlow()

    override suspend fun readBook(bookId: BookInfoId, file: PlatformFile): Pair<BookMetadata, List<ChapterInfo>> {
        logger.i { "Starting manual book read for file: ${file.name}, bookId: ${bookId.value}" }
        _progress.emit(ManualMetadataExtractionProgress.OpeningDocument)
        val state = DocumentState.open(file, bookId)
        try {
            _progress.emit(ManualMetadataExtractionProgress.ExtractingMetadata)
            val title = state.title.takeIf { it.isNotBlank() } ?: file.name.substringBeforeLast(".")
            logger.d { "Extracted title: '$title', pages: ${state.pageCount}" }
            _progress.emit(ManualMetadataExtractionProgress.ExtractedMetadata(title, state.pageCount.toString()))

            _progress.emit(ManualMetadataExtractionProgress.ExtractingCover)
            val coverPath = state.cover() ?: ""
            logger.d { "Cover path resolved: '$coverPath'" }
            _progress.emit(ManualMetadataExtractionProgress.ExtractedCover(coverPath))

            val metadata = BookMetadata(
                title = title,
                authors = state.authors.filter { it.isNotBlank() },
                tags = emptyList(),
                format = state.format,
                pageCount = state.pageCount,
                language = state.language,
                coverPath = coverPath,
                filePath = file.absolutePath(),
            )

            val chapters = extractChapters(bookId, file, state)
            logger.i { "Manual book read complete for ${bookId.value}: ${chapters.size} chapters" }
            return metadata to chapters
        } catch (t: Throwable) {
            logger.e(t) { "Failed manual book read for ${bookId.value}" }
            throw t
        } finally {
            state.close()
        }
    }

    private suspend fun extractChapters(
        bookId: BookInfoId,
        file: PlatformFile,
        state: DocumentState,
    ): List<ChapterInfo> {
        val lastPage = state.pageCount - 1
        if (lastPage < 0) return emptyList()

        _progress.emit(ManualMetadataExtractionProgress.FetchingOutline)
        val entries = state.outline.filter { it.pageIndex != null }
        logger.d { "Fetched ${entries.size} valid outline entries" }
        _progress.emit(ManualMetadataExtractionProgress.FetchedOutline(entries.size))

        if (entries.isEmpty()) return listOf(fullTextChapter(bookId, file, state, lastPage))

        val chapters = entries.mapIndexed { i, entry ->
            _progress.emit(ManualMetadataExtractionProgress.ResolvingOutlineItemStartPage(i))
            val start = entry.pageIndex!!.coerceIn(0, lastPage)
            val nextStart = entries.getOrNull(i + 1)?.pageIndex ?: state.pageCount
            val end = (nextStart - 1).coerceIn(start, lastPage)
            _progress.emit(ManualMetadataExtractionProgress.ResolvedOutlineItemPages(i, start, end))

            _progress.emit(ManualMetadataExtractionProgress.ExtractingText(start, end))
            chapterInfo(
                bookId = bookId,
                index = i,
                depth = entry.depth,
                title = entry.title.ifBlank { "Chapter ${i + 1}" },
                start = start,
                end = end,
                text = state.read(start, end),
            )
        }
        _progress.emit(ManualMetadataExtractionProgress.ExtractionComplete(chapters.size))
        return chapters
    }

    private suspend fun fullTextChapter(
        bookId: BookInfoId,
        file: PlatformFile,
        state: DocumentState,
        lastPage: Int,
    ): ChapterInfo {
        logger.w { "No outline entries found; falling back to full text chapter for ${file.name}" }
        _progress.emit(ManualMetadataExtractionProgress.FallingBackToFullText)
        val text = state.read(0, lastPage)
        _progress.emit(ManualMetadataExtractionProgress.FallbackComplete(1))
        return chapterInfo(
            bookId = bookId, index = 0, depth = 0,
            title = file.name.substringBeforeLast("."),
            start = 0, end = lastPage, text = text,
            summary = text.take(3000),
        )
    }

    private fun chapterInfo(
        bookId: BookInfoId, index: Int, depth: Int, title: String,
        start: Int, end: Int, text: String, summary: String = "",
    ) = ChapterInfo(
        id = ChapterInfoId("ch-${ChapterInfoId.generate()}"),
        bookInfoId = bookId,
        sourceStartPage = start,
        sourceEndPage = end,
        depth = depth,
        index = index,
        title = title,
        summary = summary,
        content = text,
        lastPlayedSentenceIndex = 0,
        playedDuration = Duration.ZERO,
        totalDuration = Duration.ZERO,
        isBookmarked = false,
    )
}