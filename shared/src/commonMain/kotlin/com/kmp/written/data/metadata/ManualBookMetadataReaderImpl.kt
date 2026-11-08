package com.kmp.written.data.metadata

import co.touchlab.kermit.Logger
import com.kmp.written.domain.metadata.BookMetadata
import com.kmp.written.domain.metadata.BookMetadataReader
import com.kmp.written.domain.models.BookFormat
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.ChapterInfo
import com.kmp.written.domain.models.ChapterInfoId
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.absolutePath
import io.github.vinceglb.filekit.cacheDir
import io.github.vinceglb.filekit.extension
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readBytes
import io.github.vinceglb.filekit.resolve
import io.github.vinceglb.filekit.write
import io.github.yuroyami.kitepdf.PdfDocument
import io.github.yuroyami.kitepdf.PdfPage
import io.github.yuroyami.kitepdf.core.KiteDocument
import io.github.yuroyami.kitepdf.core.KiteOutlineItem
import io.github.yuroyami.kitepdf.epub.EpubDocument
import io.github.yuroyami.kitepdf.epub.EpubPage
import io.github.yuroyami.kitepdf.skia.EpubPageRasterizer
import io.github.yuroyami.kitepdf.skia.PdfPageRasterizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import kotlin.time.Duration
import kotlin.time.measureTimedValue

class ManualBookMetadataReaderImpl : BookMetadataReader {

    private val logger = Logger.withTag("ManualBookMetadataReaderImpl")

    private var bookDoc: KiteDocument? = null

    override suspend fun getBookMetadata(
        bookId: BookInfoId,
        file: PlatformFile
    ): BookMetadata = withContext(Dispatchers.IO) {
        logger.i { "[getBookMetadata] START -> bookId: ${bookId.value}, file: ${file.name}" }

        val (bytes, readTime) = measureTimedValue { file.readBytes() }
        logger.i { "[getBookMetadata] Read ${bytes.size} bytes in ${readTime.inWholeMilliseconds}ms" }

        val extension = file.extension.lowercase()
        val format = when (extension) {
            "epub" -> BookFormat.EPUB
            else -> BookFormat.PDF
        }
        logger.i { "[getBookMetadata] Format resolved as: $format (extension: $extension)" }

        val (doc, openTime) = measureTimedValue {
            when (format) {
                BookFormat.EPUB -> EpubDocument.open(bytes)
                BookFormat.PDF -> PdfDocument.open(bytes)
            }
        }
        logger.i { "[getBookMetadata] Document opened in ${openTime.inWholeMilliseconds}ms" }

        bookDoc = doc

        val cleanTitle = doc.metadata.title?.takeIf { it.isNotBlank() }
            ?: file.name.substringBeforeLast(".")
        logger.i { "[getBookMetadata] Title: '$cleanTitle' (raw metadata title: '${doc.metadata.title}')" }

        val authors = doc.metadata.authors.filter { it.isNotBlank() }
        logger.i { "[getBookMetadata] Authors: $authors" }

        val language = doc.metadata.language?.takeIf { it.isNotBlank() } ?: "en"
        logger.i { "[getBookMetadata] Language: '$language'" }

        val (pageCount, pageCountTime) = measureTimedValue { doc.pageCount }
        logger.i { "[getBookMetadata] Total Page Count: $pageCount (evaluated in ${pageCountTime.inWholeMilliseconds}ms)" }

        val (coverPath, coverTime) = measureTimedValue {
            extractAndSaveCover(bookId, doc) ?: ""
        }
        logger.i { "[getBookMetadata] Cover extracted to: '$coverPath' in ${coverTime.inWholeMilliseconds}ms" }

        val metadata = BookMetadata(
            title = cleanTitle,
            authors = authors,
            tags = emptyList(),
            format = format,
            pageCount = pageCount,
            language = language,
            coverPath = coverPath,
            filePath = file.absolutePath()
        )
        logger.i { "[getBookMetadata] FINISHED -> $metadata" }
        metadata
    }

    override suspend fun getBookChapters(
        bookId: BookInfoId,
        file: PlatformFile
    ): List<ChapterInfo> = withContext(Dispatchers.IO) {
        logger.i { "[getBookChapters] START -> bookId: ${bookId.value}, file: ${file.name}" }

        val (bytes, readTime) = measureTimedValue { file.readBytes() }
        logger.i { "[getBookChapters] Read ${bytes.size} bytes in ${readTime.inWholeMilliseconds}ms" }

        val format = when (file.extension.lowercase()) {
            "epub" -> BookFormat.EPUB
            else -> BookFormat.PDF
        }

        val (doc, openTime) = measureTimedValue {
            when (format) {
                BookFormat.EPUB -> EpubDocument.open(bytes)
                BookFormat.PDF -> PdfDocument.open(bytes)
            }
        }
        logger.i { "[getBookChapters] Document opened in ${openTime.inWholeMilliseconds}ms" }

        bookDoc = doc
        val (outline, outlineTime) = measureTimedValue { doc.outline }
        logger.i { "[getBookChapters] Fetched outline in ${outlineTime.inWholeMilliseconds}ms -> ${outline.size} root entries" }

        if (outline.isNotEmpty()) {
            val flattenedItems = flattenOutline(outline)
            logger.i { "[getBookChapters] Flattened outline contains ${flattenedItems.size} chapter entries" }

            val (totalPages, totalPagesTime) = measureTimedValue { doc.pageCount }
            logger.i { "[getBookChapters] Evaluated total pages: $totalPages in ${totalPagesTime.inWholeMilliseconds}ms" }

            val chapters = mutableListOf<ChapterInfo>()

            for (i in flattenedItems.indices) {
                val (item, depth) = flattenedItems[i]
                val startPage = resolveStartPage(item)
                val nextStartPage = flattenedItems.getOrNull(i + 1)?.let { resolveStartPage(item) } ?: totalPages

                val endPage = if (nextStartPage > startPage) nextStartPage else startPage + 1

                logger.d { "[getBookChapters] Chapter $i ('${item.title}'): page range $startPage..$endPage (depth $depth)" }

                val (chapterText, textTime) = measureTimedValue {
                    extractTextForRange(doc, startPage, endPage)
                }
                logger.d { "[getBookChapters] Chapter $i text extracted (${chapterText.length} chars) in ${textTime.inWholeMilliseconds}ms" }

                chapters.add(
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
            logger.i { "[getBookChapters] FINISHED -> Extracted ${chapters.size} chapters from outline" }
            chapters
        } else {
            logger.w { "[getBookChapters] No document outline found for ${file.name}. Creating fallback full-text chapter." }
            val (totalPages, totalPagesTime) = measureTimedValue { doc.pageCount }
            logger.i { "[getBookChapters] Evaluated total pages: $totalPages in ${totalPagesTime.inWholeMilliseconds}ms" }

            val (fullText, textTime) = measureTimedValue {
                extractTextForRange(doc, 0, (totalPages - 1).coerceAtLeast(0))
            }
            logger.i { "[getBookChapters] Extracted fallback full text (${fullText.length} chars) in ${textTime.inWholeMilliseconds}ms" }

            val fallbackChapter = listOf(
                ChapterInfo(
                    id = ChapterInfoId("ch-${ChapterInfoId.generate()}"),
                    bookInfoId = bookId,
                    sourceStartPage = 0,
                    sourceEndPage = (totalPages - 1).coerceAtLeast(0),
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
            fallbackChapter
        }
    }

    private suspend fun extractAndSaveCover(bookId: BookInfoId, doc: KiteDocument): String? {
        logger.i { "[extractAndSaveCover] START for bookId: ${bookId.value}" }
        return try {
            if (doc.pageCount == 0) {
                logger.w { "[extractAndSaveCover] Document pageCount is 0, returning null" }
                return null
            }
            val firstPage = doc.pages[0]
            logger.d { "[extractAndSaveCover] Loading content for page 0..." }
            val (_, loadTime) = measureTimedValue { firstPage.loadContent() }
            logger.d { "[extractAndSaveCover] Page 0 content loaded in ${loadTime.inWholeMilliseconds}ms" }

            val (skiaImage: Image?, renderTime) = measureTimedValue {
                when (doc) {
                    is PdfDocument -> PdfPageRasterizer.renderToImage(firstPage as PdfPage)
                    is EpubDocument -> EpubPageRasterizer.renderToImage(firstPage as EpubPage)
                    else -> null
                }
            }
            if (skiaImage == null) {
                logger.w { "[extractAndSaveCover] Failed to rasterize page 0 image (skiaImage is null)" }
                return null
            }
            logger.d { "[extractAndSaveCover] Page 0 rasterized (${skiaImage.width}x${skiaImage.height}) in ${renderTime.inWholeMilliseconds}ms" }

            val pngData = skiaImage.encodeToData(EncodedImageFormat.PNG) ?: run {
                logger.w { "[extractAndSaveCover] Failed to encode image to PNG" }
                return null
            }

            val fileName = "cover_image_${bookId.value}.png"
            val targetFile = FileKit.cacheDir.resolve(fileName)
            targetFile.write(pngData.bytes)
            val path = targetFile.absolutePath()
            logger.i { "[extractAndSaveCover] Cover saved (${pngData.bytes.size} bytes) to path: $path" }
            path
        } catch (t: Throwable) {
            logger.e(t) { "[extractAndSaveCover] Failed to extract/save cover image for bookId: ${bookId.value}" }
            null
        }
    }

    private fun flattenOutline(
        items: List<KiteOutlineItem>,
        currentDepth: Int = 0
    ): List<Pair<KiteOutlineItem, Int>> {
        val result = mutableListOf<Pair<KiteOutlineItem, Int>>()
        for (item in items) {
            logger.d { "[flattenOutline] Found outline item: '${item.title}' at depth $currentDepth (pageIndex: ${resolveStartPage(item)})" }
            result.add(item to currentDepth)
            if (item.children.isNotEmpty()) {
                result.addAll(flattenOutline(item.children, currentDepth + 1))
            }
        }
        return result
    }

    private fun resolveStartPage(item: KiteOutlineItem): Int {
        val document = bookDoc!!
        item.pageIndex?.let { return it }
        item.target?.chapter?.let { chapterIndex ->
            if (chapterIndex in 0 until document.chapterCount) {
                var sum = 0
                for (c in 0 until chapterIndex) {
                    sum += document.pageCountIn(c)
                }
                return sum
            }
        }
        return 0
    }

    private suspend fun extractTextForRange(doc: KiteDocument, startPage: Int, endPage: Int): String = withContext(Dispatchers.Default) {
        return@withContext try {
            val sb = StringBuilder()
            val from = startPage.coerceIn(0, doc.pageCount - 1)
            val to = endPage.coerceIn(from, doc.pageCount - 1)
            logger.d { "[extractTextForRange] Extracting text for pages $from to $to..." }

            for (p in from..to) {
                val page = doc.pages[p]
                val (_, loadTime) = measureTimedValue { page.loadContent() }
                val text = page.textContent()?.plainText ?: ""
                logger.v { "[extractTextForRange] Page $p loaded in ${loadTime.inWholeMilliseconds}ms -> ${text.length} chars" }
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
