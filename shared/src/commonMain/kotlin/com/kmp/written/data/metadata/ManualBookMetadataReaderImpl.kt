package com.kmp.written.data.metadata

import co.touchlab.kermit.Logger
import com.kmp.written.domain.metadata.BookMetadata
import com.kmp.written.domain.metadata.BookMetadataReader
import com.kmp.written.domain.models.BookFormat
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.ChapterInfo
import com.kmp.written.domain.models.ChapterInfoId
import com.kmp.written.domain.player.pipeline.estimateTextDuration
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.absolutePath
import io.github.vinceglb.filekit.createDirectories
import io.github.vinceglb.filekit.exists
import io.github.vinceglb.filekit.extension
import io.github.vinceglb.filekit.filesDir
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readBytes
import io.github.vinceglb.filekit.resolve
import io.github.vinceglb.filekit.write
import io.github.yuroyami.kitepdf.PdfDocument
import io.github.yuroyami.kitepdf.PdfPage
import io.github.yuroyami.kitepdf.core.KiteDocument
import io.github.yuroyami.kitepdf.core.KiteOutlineItem
import io.github.yuroyami.kitepdf.epub.EpubDocument
import com.kmp.written.domain.metadata.ManualMetadataExtractionProgress
import com.kmp.written.domain.metadata.MetadataExtractionProgress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext
import kotlin.time.Duration
import kotlin.time.measureTimedValue

/**
 * The core of the [BookMetadataReader] interface.
 */
class ManualBookMetadataReaderImpl : BookMetadataReader {

    private val logger = Logger.withTag("ManualBookMetadataReaderImpl")
    private var cachedDocument: Pair<String, KiteDocument>? = null

    private val _progress = MutableSharedFlow<MetadataExtractionProgress>(extraBufferCapacity = 64)
    override val progress: Flow<MetadataExtractionProgress> = _progress.asSharedFlow()

    override suspend fun getBookMetadata(
        bookId: BookInfoId,
        file: PlatformFile
    ): BookMetadata = withContext(Dispatchers.IO) {
        logger.i { "[getBookMetadata] START -> bookId: ${bookId.value}, file: ${file.name}" }
        _progress.emit(ManualMetadataExtractionProgress.OpeningDocument)

        val path = file.absolutePath()
        val doc = getOrOpenCachedDoc(file)

        _progress.emit(ManualMetadataExtractionProgress.ExtractingMetadata)
        val cleanTitle = doc.metadata.title?.takeIf { it.isNotBlank() }
            ?: file.name.substringBeforeLast(".")
        logger.i { "[getBookMetadata] Title: '$cleanTitle' (raw metadata title: '${doc.metadata.title}')" }

        val authors = doc.metadata.authors.filter { it.isNotBlank() }
        logger.i { "[getBookMetadata] Authors: $authors" }

        val language = doc.metadata.language?.takeIf { it.isNotBlank() } ?: "en"
        logger.i { "[getBookMetadata] Language: '$language'" }

        val (pageCount, pageCountTime) = measureTimedValue { doc.pageCount }
        logger.i { "[getBookMetadata] Total Page Count: $pageCount (evaluated in ${pageCountTime.inWholeMilliseconds}ms)" }
        _progress.emit(ManualMetadataExtractionProgress.ExtractedMetadata(cleanTitle, pageCount.toString()))

        _progress.emit(ManualMetadataExtractionProgress.ExtractingCover)
        val (coverPath, coverTime) = measureTimedValue {
            extractAndSaveCover(bookId, doc) ?: ""
        }
        logger.i { "[getBookMetadata] Cover extracted to: '$coverPath' in ${coverTime.inWholeMilliseconds}ms" }
        _progress.emit(ManualMetadataExtractionProgress.ExtractedCover(coverPath))

        val format = resolveFormat(file)

        val metadata = BookMetadata(
            title = cleanTitle,
            authors = authors,
            tags = emptyList(),
            format = format,
            pageCount = pageCount,
            language = language,
            coverPath = coverPath,
            filePath = path
        )
        logger.i { "[getBookMetadata] FINISHED -> $metadata" }
        metadata
    }

    override suspend fun getBookChapters(
        bookId: BookInfoId,
        file: PlatformFile
    ): List<ChapterInfo> = withContext(Dispatchers.IO) {
        logger.i { "[getBookChapters] START -> bookId: ${bookId.value}, file: ${file.name}" }

        val doc = getOrOpenCachedDoc(file)

        val totalPages = doc.pageCount
        if (totalPages == 0) {
            logger.w { "[getBookChapters] Document has 0 pages, returning no chapters" }
            cachedDocument = null
            return@withContext emptyList()
        }
        val lastPage = totalPages - 1

        _progress.emit(ManualMetadataExtractionProgress.FetchingOutline)
        val (outline, outlineTime) = measureTimedValue { doc.outline }
        logger.i { "[getBookChapters] Fetched outline in ${outlineTime.inWholeMilliseconds}ms -> ${outline.size} root entries" }
        _progress.emit(ManualMetadataExtractionProgress.FetchedOutline(outline.size))

        val chapters = if (outline.isNotEmpty()) {
            val flattenedItems = flattenOutline(doc, outline)
            logger.i { "[getBookChapters] Flattened outline contains ${flattenedItems.size} chapter entries" }

            val result = mutableListOf<ChapterInfo>()

            for (i in flattenedItems.indices) {
                _progress.emit(ManualMetadataExtractionProgress.ResolvingOutlineItemStartPage(i))
                val (item, depth) = flattenedItems[i]

                val startPage = resolveStartPage(doc, item).coerceIn(0, lastPage)

                // Inclusive end: the page before the next chapter starts, or the last page.
                val nextStartPage = flattenedItems.getOrNull(i + 1)
                    ?.let { resolveStartPage(doc, it.first) }
                    ?: totalPages
                val endPage = (nextStartPage - 1).coerceIn(startPage, lastPage)
                _progress.emit(ManualMetadataExtractionProgress.ResolvedOutlineItemPages(i, startPage, endPage))

                logger.d { "[getBookChapters] Chapter $i ('${item.title}'): pages $startPage..$endPage inclusive (depth $depth)" }

                _progress.emit(ManualMetadataExtractionProgress.ExtractingText(startPage, endPage))
                val (chapterText, textTime) = measureTimedValue {
                    extractTextForRange(doc, startPage, endPage)
                }
                logger.d { "[getBookChapters] Chapter $i text extracted (${chapterText.length} chars) in ${textTime.inWholeMilliseconds}ms" }

                result.add(
                    ChapterInfo(
                        id = ChapterInfoId("ch-${ChapterInfoId.generate()}"),
                        bookInfoId = bookId,
                        sourceStartPage = startPage,
                        sourceEndPage = endPage,
                        depth = depth,
                        index = i,
                        title = item.title.ifBlank { "Chapter ${i + 1}" },
                        summary = "",
                        content = chapterText,
                        lastPlayedSentenceIndex = 0,
                        playedDuration = Duration.ZERO,
                        totalDuration = Duration.ZERO,
                        isBookmarked = false
                    )
                )
            }
            logger.i { "[getBookChapters] FINISHED -> Extracted ${result.size} chapters from outline" }
            _progress.emit(ManualMetadataExtractionProgress.ExtractionComplete(result.size))
            result
        } else {
            logger.w { "[getBookChapters] No document outline found for ${file.name}. Creating fallback full-text chapter." }
            _progress.emit(ManualMetadataExtractionProgress.FallingBackToFullText)

            val (fullText, textTime) = measureTimedValue {
                extractTextForRange(doc, 0, lastPage)
            }
            logger.i { "[getBookChapters] Extracted fallback full text (${fullText.length} chars) in ${textTime.inWholeMilliseconds}ms" }

            val fallbackChapter = listOf(
                ChapterInfo(
                    id = ChapterInfoId("ch-${ChapterInfoId.generate()}"),
                    bookInfoId = bookId,
                    sourceStartPage = 0,
                    sourceEndPage = lastPage,
                    depth = 0,
                    index = 0,
                    title = file.name.substringBeforeLast("."),
                    summary = fullText.take(3000),
                    content = fullText,
                    lastPlayedSentenceIndex = 0,
                    playedDuration = Duration.ZERO,
                    totalDuration = Duration.ZERO,
                    isBookmarked = false
                )
            )
            logger.i { "[getBookChapters] FINISHED -> Created 1 fallback chapter" }
            _progress.emit(ManualMetadataExtractionProgress.FallbackComplete(1))
            fallbackChapter
        }

        cachedDocument = null
        chapters
    }

    private suspend fun getOrOpenCachedDoc(file: PlatformFile): KiteDocument {
        val path = file.absolutePath()
        val cached = cachedDocument
        if (cached != null && cached.first == path) {
            return cached.second
        }

        val (bytes, readTime) = measureTimedValue { file.readBytes() }
        logger.i { "[getOrOpenCachedDoc] Read ${bytes.size} bytes in ${readTime.inWholeMilliseconds}ms" }

        val format = resolveFormat(file)
        val (openedDoc, openTime) = measureTimedValue { openDocument(format, bytes) }
        logger.i { "[getOrOpenCachedDoc] Document opened in ${openTime.inWholeMilliseconds}ms" }

        cachedDocument = path to openedDoc
        return openedDoc
    }

    private fun resolveFormat(file: PlatformFile): BookFormat =
        when (file.extension.lowercase()) {
            "epub" -> BookFormat.EPUB
            else -> BookFormat.PDF
        }

    private fun openDocument(format: BookFormat, bytes: ByteArray): KiteDocument =
        when (format) {
            BookFormat.EPUB -> EpubDocument.open(bytes)
            BookFormat.PDF -> PdfDocument.open(bytes)
        }

    private suspend fun extractAndSaveCover(bookId: BookInfoId, doc: KiteDocument): String? {
        logger.i { "[extractAndSaveCover] START for bookId: ${bookId.value}" }
        return try {
            if (doc.pageCount == 0) {
                logger.w { "[extractAndSaveCover] Document pageCount is 0, returning null" }
                return null
            }

            val (pngBytes, renderTime) = measureTimedValue { renderCoverPng(doc) }
            if (pngBytes == null || pngBytes.isEmpty()) {
                logger.w { "[extractAndSaveCover] renderCoverPng returned null or empty bytes" }
                return null
            }
            logger.d { "[extractAndSaveCover] Cover rendered (${pngBytes.size} bytes) in ${renderTime.inWholeMilliseconds}ms" }

            val fileName = "cover_image_${bookId.value}.png"
            val coversDir = FileKit.filesDir.resolve("covers")
            if (!coversDir.exists()) {
                coversDir.createDirectories()
            }
            val targetFile = coversDir.resolve(fileName)
            targetFile.write(pngBytes)
            val path = targetFile.absolutePath()
            logger.i { "[extractAndSaveCover] Cover saved to path: $path" }
            path
        } catch (t: Throwable) {
            logger.e(t) { "[extractAndSaveCover] Failed to extract/save cover image for bookId: ${bookId.value}" }
            null
        }
    }

    private fun flattenOutline(
        doc: KiteDocument,
        items: List<KiteOutlineItem>,
        currentDepth: Int = 0
    ): List<Pair<KiteOutlineItem, Int>> {
        val result = mutableListOf<Pair<KiteOutlineItem, Int>>()
        for (item in items) {
            logger.d { "[flattenOutline] Found outline item: '${item.title}' at depth $currentDepth (pageIndex: ${resolveStartPage(doc, item)})" }
            result.add(item to currentDepth)
            if (item.children.isNotEmpty()) {
                result.addAll(flattenOutline(doc, item.children, currentDepth + 1))
            }
        }
        return result
    }

    private fun resolveStartPage(doc: KiteDocument, item: KiteOutlineItem): Int {
        item.pageIndex?.let { return it }
        item.target?.chapter?.let { chapterIndex ->
            if (chapterIndex in 0 until doc.chapterCount) {
                var sum = 0
                for (c in 0 until chapterIndex) {
                    sum += doc.pageCountIn(c)
                }
                return sum
            }
        }
        return 0
    }

    /** Extracts text for pages [startPage]..[endPage], both inclusive. */
    private suspend fun extractTextForRange(
        doc: KiteDocument,
        startPage: Int,
        endPage: Int
    ): String = withContext(Dispatchers.Default) {
        val pageCount = doc.pageCount
        if (pageCount == 0) return@withContext ""

        try {
            val from = startPage.coerceIn(0, pageCount - 1)
            val to = endPage.coerceIn(from, pageCount - 1)
            logger.d { "[extractTextForRange] Extracting text for pages $from..$to (inclusive)" }

            val sb = StringBuilder()
            for (p in from..to) {
                val page = doc.pages[p]
                page.loadContent()
                val text = (page as? PdfPage)?.extractText()
                    ?: page.textContent()?.plainText
                    ?: ""
                if (text.isNotBlank()) {
                    if (sb.isNotEmpty()) sb.append("\n\n")
                    sb.append(text)
                }
            }
            sb.toString()
        } catch (t: Throwable) {
            logger.e(t) { "[extractTextForRange] Failed to extract text for page range $startPage..$endPage" }
            ""
        }
    }
}
