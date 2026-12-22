package com.kmp.written.data.metadata.exp

import com.kmp.written.data.metadata.renderCoverPng
import com.kmp.written.domain.models.BookFormat
import com.kmp.written.domain.models.BookInfoId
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
import io.github.yuroyami.kitepdf.core.KitePage
import io.github.yuroyami.kitepdf.core.KiteRole
import io.github.yuroyami.kitepdf.epub.EpubDocument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class DocumentState(
    val bytes: Int,
    val bookId: BookInfoId,
    val format: BookFormat,
    fileName: String,
    filePath: String,
    private val document: KiteDocument
) : SourceState {

    override val id: String = filePath
    override val embeddedTitle: String? = document.metadata.title?.trim()?.takeIf { it.isNotEmpty() }
    override val title: String = embeddedTitle ?: fileName
    override val authors: List<String> = document.metadata.authors
    override val language: String = document.metadata.language ?: "en"
    override val pageCount: Int = document.pageCount
    override val outline: List<SourceOutlineEntry> = flatten(document.outline)
    override val sizeBytes: Int = bytes
    override val technicalMetadata: Map<String, String> = buildMap {
        when (document) {
            is PdfDocument -> {
                val info = document.info
                info.subject?.takeIf { it.isNotBlank() }?.let { put("subject", it) }
                info.keywords?.takeIf { it.isNotBlank() }?.let { put("keywords", it) }
                info.creator?.takeIf { it.isNotBlank() }?.let { put("creator", it) }
                info.producer?.takeIf { it.isNotBlank() }?.let { put("producer", it) }
            }
            is EpubDocument -> {
                val meta = document.epubMetadata
//                meta.description?.takeIf { it.isNotBlank() }?.let { put("subject", it) }
//                if (meta.subjects.isNotEmpty()) {
//                    put("keywords", meta.subjects.joinToString(", "))
//                }
//                meta.publisher?.takeIf { it.isNotBlank() }?.let { put("publisher", it) }
                meta.identifier?.takeIf { it.isNotBlank() }?.let { put("identifier", it) }
//                meta.date?.takeIf { it.isNotBlank() }?.let { put("date", it) }
            }
        }
    }

    private val lock = Mutex()
    private val textCache = HashMap<Int, String>()

    override fun close() {
        textCache.clear()
    }

    /**
     * Validatables
     */
    override fun requirePage(pageIndex: Int, argName: String) {
        require(pageCount > 0) { "This file has no pages" }
        require(pageIndex in 0 until pageCount) {
            "$argName=$pageIndex is out of range. This file has $pageCount pages, valid $argName is 0..${pageCount - 1}."
        }
    }

    /**
     * Inspectables
     */
    override suspend fun headings(pageIndex: Int): List<SourceHeading> {
        requirePage(pageIndex)
        return lock.withLock {
            withContext(Dispatchers.Default) {
                val page = pageAt(pageIndex)
                page.loadContent()
                page.readingOrder()
                    .filter { it.role == KiteRole.HEADING && it.text.isNotBlank() }
                    .map { item ->
                        SourceHeading(
                            level = item.headingLevel,
                            text = item.text.trim()
                        )
                    }
            }
        }
    }


    /**
     * Readables
     */
    override suspend fun read(pageIndex: Int): String {
        requirePage(pageIndex)
        return lock.withLock {
            textCache[pageIndex] ?: withContext(Dispatchers.Default) {
                extractPageText(pageIndex)
            }.also { extractedText ->
                textCache[pageIndex] = extractedText
            }
        }
    }

    override suspend fun read(fromPage: Int, toPage: Int): String {
        requirePage(fromPage, "fromPage")
        requirePage(toPage, "toPage")
        require(fromPage <= toPage) {
            "from ($fromPage) must not be greater than to ($toPage)"
        }

        val sb = StringBuilder()
        for (page in fromPage..toPage) {
            val text = read(pageIndex = page)
            if (text.isBlank()) continue
            if (sb.isNotEmpty()) sb.append("\n\n")
            sb.append(text)
        }
        return sb.toString()
    }


    /**
     * Measurables
     */
    override suspend fun textLength(fromPage: Int, toPage: Int): List<PageTextLength> {
        requirePage(fromPage, "fromPage")
        requirePage(toPage, "toPage")
        require(fromPage <= toPage) { "from ($fromPage) must not be greater than to ($toPage)." }

        return (fromPage..toPage).map { page ->
            PageTextLength(
                pageIndex = page,
                charCount = read(page).length
            )
        }
    }


    /**
     * Searchables
     */
    override suspend fun find(
        fromPage: Int,
        toPage: Int,
        maxResults: Int,
        matches: (String) -> Boolean
    ): SearchResult {
        require(pageCount > 0) { "This file has no pages."}

        val resolvedTo = if (toPage < 0) pageCount - 1 else toPage

        requirePage(fromPage, "fromPage")
        requirePage(resolvedTo, "toPage")
        require(fromPage <= resolvedTo) { "fromPage ($fromPage) must not be greater than to ($resolvedTo)." }
        require(maxResults > 0) { "maxResults ($maxResults) must be greater than 0." }

        val hits = ArrayList<SearchMatch>()
        var lastScannedPage = fromPage
        var stoppedEarly = false

        scan@ for (page in fromPage..resolvedTo) {
            lastScannedPage = page
            for (raw in read(page).lineSequence()) {
                val line = raw.trim()
                if (line.isEmpty() || !matches(line)) continue
                hits += SearchMatch(
                    pageIndex = page,
                    line = line
                )
                if (hits.size >= maxResults) {
                    stoppedEarly = true
                    break@scan
                }
            }
        }
        return SearchResult(
            matches = hits,
            fromPage = fromPage,
            toPage = resolvedTo,
            lastScannedPage = lastScannedPage,
            stoppedAtLimit = stoppedEarly
        )
    }

    /**
     * Artefactables
     */
    override suspend fun cover(): String? {
        return saveCover(bookId = bookId)
    }

    override suspend fun images(pageIndex: Int): List<ArtefactImage> {
        requirePage(pageIndex)
        return lock.withLock {
            withContext(Dispatchers.Default) {
                val page = pageAt(pageIndex)
                page.loadContent()

                val items = page.readingOrder()
                val results = ArrayList<ArtefactImage>()

                items.forEachIndexed { index, item ->
                    if (item.role == KiteRole.IMAGE) {
                        val nextCaption = items.getOrNull(index + 1)
                            ?.takeIf { it.role == KiteRole.CAPTION }
                            ?.text
                            ?.trim()
                            .orEmpty()

                        val alt = item.text.trim().ifEmpty { nextCaption }

                        results += ArtefactImage(
                            pageIndex = pageIndex,
                            ref = "page:$pageIndex#image-${results.size}",
                            altText = alt
                        )
                    }
                }
                results
            }
        }
    }

    override suspend fun images(
        fromPage: Int,
        toPage: Int
    ): List<ArtefactImage> {
        requirePage(fromPage, "fromPage")
        requirePage(toPage, "toPage")
        require(fromPage <= toPage) { "from ($fromPage) must not be greater than to ($toPage)." }

        return (fromPage..toPage).flatMap { page -> images(page) }
    }

    override suspend fun links(pageIndex: Int): List<ArtefactLink> {
        requirePage(pageIndex)
        return lock.withLock {
            withContext(Dispatchers.Default) {
                val page = pageAt(pageIndex)
                page.loadContent()

                page.hyperlinks
                    .mapNotNull { link ->
                        link.uri
                            ?.trim()
                            ?.takeIf { it.isNotEmpty() }
                    }
                    .distinct()
                    .map { uri ->
                        ArtefactLink(
                            pageIndex = pageIndex,
                            ref = uri,
                        )
                    }
            }
        }
    }

    override suspend fun links(fromPage: Int, toPage: Int): List<ArtefactLink> {
        requirePage(fromPage, "fromPage")
        requirePage(toPage, "toPage")
        require(fromPage <= toPage) { "from ($fromPage) must not be greater than to ($toPage)." }

        return (fromPage..toPage).flatMap { page -> links(page) }
    }

    // Helpers
    suspend fun saveCover(bookId: BookInfoId): String? {
        val pngBytes = renderCoverPng(document) ?: return null
        val coversDir = FileKit.filesDir.resolve("covers")
        if (!coversDir.exists()) coversDir.createDirectories()
        val targetFile = coversDir.resolve("cover_image_${bookId.value}.png")
        targetFile.write(pngBytes)
        return targetFile.absolutePath()
    }

    private fun extractPageText(index: Int): String {
        val page = pageAt(index)
        page.loadContent()
        return (page as? PdfPage)?.extractText()
            ?: page.textContent()?.plainText
            ?: ""
    }

    private fun pageAt(index: Int): KitePage {
        val location = document.locationOf(index)
        return if (location != null) document.page(location) else document.pages[index]
    }

    private fun flatten(
        items: List<KiteOutlineItem>,
        startDepth: Int = 0,
    ): List<SourceOutlineEntry> {
        val out = ArrayList<SourceOutlineEntry>()
        for (item in items) {
            out += SourceOutlineEntry(
                depth = startDepth,
                pageIndex = startPageOf(item),
                title = item.title.trim(),
            )
            if (item.children.isNotEmpty()) {
                out += flatten(item.children, startDepth + 1)
            }
        }
        return out
    }

    private fun startPageOf(item: KiteOutlineItem): Int? {
        item.pageIndex?.let { return it }
        item.target?.chapter?.let { chapterIndex ->
            if (chapterIndex in 0 until document.chapterCount) {
                var sum = 0
                for (c in 0 until chapterIndex) sum += document.pageCountIn(c)
                return sum
            }
        }
        return null
    }

    companion object {
        suspend fun open(file: PlatformFile, bookId: BookInfoId): DocumentState {
            val bytes = withContext(Dispatchers.IO) { file.readBytes() }
            return withContext(Dispatchers.Default) {
                val format = formatOf(file)
                val openedDocument = when (format) {
                    BookFormat.EPUB -> EpubDocument.open(bytes)
                    BookFormat.PDF -> PdfDocument.open(bytes)
                }
                DocumentState(
                    bookId = bookId,
                    format = format,
                    fileName = file.name.substringBeforeLast("."),
                    filePath = file.absolutePath(),
                    bytes = bytes.size,
                    document = openedDocument
                )
            }
        }

        fun formatOf(file: PlatformFile): BookFormat =
            when (file.extension.lowercase()) {
                "epub" -> BookFormat.EPUB
                "pdf" -> BookFormat.PDF
                else -> error { "Unsupported document format: ${file.extension}." }
            }
    }
}