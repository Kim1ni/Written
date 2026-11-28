package com.kmp.written.data.metadata.curator

import ai.koog.agents.core.tools.ToolException
import com.kmp.written.domain.models.BookFormat
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.extension
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readBytes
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

/**
 * One opened book. The curator's tools and the reader both go through this class, so a book is opened,
 * laid out and text-extracted exactly once per import.
 *
 * Thread-safety: every touch of KitePDF page objects happens under [lock], so the agent may run tools in
 * parallel without us having to know whether KitePDF is thread-safe.
 *
 * Page indices are 0-based and global (the same unit the rest of the app uses for sourceStartPage/EndPage).
 */
internal class DocumentSession private constructor(
    val fileName: String,
    val extension: String,
    val format: BookFormat,
    val sizeBytes: Int,
    val document: KiteDocument,
    val pageCount: Int,
    val outline: List<OutlineEntry>,
) {

    data class OutlineEntry(val depth: Int, val pageIndex: Int?, val title: String)

    private val lock = Mutex()
    private val textCache = HashMap<Int, String>()

    val embeddedLanguage: String? get() = document.metadata.language?.takeIf { it.isNotBlank() }

    fun close() {
        textCache.clear()
    }

    // ───────────────────────── validation (messages go straight back to the model) ─────────────────────────

    fun requirePage(index: Int, argName: String = "pageIndex") {
        if (index !in 0 until pageCount) {
            throw ToolException.ValidationFailure(
                "$argName=$index is out of range. This file has $pageCount pages, valid pageIndex is 0..${pageCount - 1}."
            )
        }
    }

    // ───────────────────────── reads ─────────────────────────

    fun embeddedMetadata(includeTechnical: Boolean): String = buildString {
        val meta = document.metadata
        appendLine("title: ${meta.title.orNone()}")
        appendLine("authors: ${meta.authors.filter { it.isNotBlank() }.joinToString("; ").orNone()}")
        appendLine("language: ${meta.language.orNone()}")
        if (includeTechnical) {
            val doc = document
            if (doc is PdfDocument) {
                val info = doc.info
                appendLine("subject: ${info.subject.orNone()}")
                appendLine("keywords: ${info.keywords.orNone()}")
                appendLine("creator: ${info.creator.orNone()}")
                appendLine("producer: ${info.producer.orNone()}")
            } else {
                appendLine("(EPUB files carry no technical fields beyond the ones above)")
            }
        }
    }.trimEnd()

    /** Text of one page, cached. Empty string when the page has no extractable text. */
    suspend fun pageText(index: Int): String = lock.withLock {
        textCache[index] ?: withContext(Dispatchers.Default) { extractPageText(index) }
            .also { textCache[index] = it }
    }

    /** Text of pages [from]..[to] inclusive, blank pages skipped, pages separated by a blank line. */
    suspend fun textOfRange(from: Int, to: Int): String {
        val sb = StringBuilder()
        for (page in from..to) {
            val text = pageText(page)
            if (text.isBlank()) continue
            if (sb.isNotEmpty()) sb.append("\n\n")
            sb.append(text)
        }
        return sb.toString()
    }

    /** Headings the file itself declares on a page (tagged PDF structure, EPUB h1..h6) as level to text. */
    suspend fun declaredHeadings(index: Int): List<Pair<Int, String>> = lock.withLock {
        withContext(Dispatchers.Default) {
            val page = pageAt(index)
            page.loadContent()
            page.readingOrder()
                .filter { it.role == KiteRole.HEADING && it.text.isNotBlank() }
                .map { it.headingLevel to it.text.trim() }
        }
    }

    /** Character count of each page in [from]..[to], as "page:count" pairs. */
    suspend fun textLengths(from: Int, to: Int): List<Pair<Int, Int>> =
        (from..to).map { page -> page to pageText(page).length }

    /**
     * Scans pages [fromPage]..[toPage] (-1 = last page) line by line and returns "page|line" rows for every
     * line accepted by [matches], stopping at [maxResults].
     */
    suspend fun findLines(
        fromPage: Int,
        toPage: Int,
        maxResults: Int,
        matches: (String) -> Boolean,
    ): String {
        val to = if (toPage < 0) pageCount - 1 else toPage
        requirePage(fromPage, "fromPage")
        requirePage(to, "toPage")
        if (fromPage > to) {
            throw ToolException.ValidationFailure("fromPage ($fromPage) must not be greater than toPage ($to).")
        }

        val rows = ArrayList<String>()
        var lastScanned = fromPage
        var stoppedEarly = false
        scan@ for (page in fromPage..to) {
            lastScanned = page
            for (raw in pageText(page).lineSequence()) {
                val line = raw.trim()
                if (line.isEmpty() || !matches(line)) continue
                rows += "$page|${line.take(120)}"
                if (rows.size >= maxResults) {
                    stoppedEarly = true
                    break@scan
                }
            }
        }

        return buildString {
            if (rows.isEmpty()) {
                append("No matching lines on pages $fromPage..$to.")
            } else {
                appendLine("${rows.size} matching line(s), format page|line, scanned pages $fromPage..$lastScanned:")
                rows.forEach { appendLine(it) }
                if (stoppedEarly) {
                    append("Stopped at maxResults. Continue with fromPage=${lastScanned + 1}, or make the query more specific.")
                }
            }
        }.trimEnd()
    }

    // ───────────────────────── internals (call only under [lock] / Dispatchers.Default) ─────────────────────────

    private fun extractPageText(index: Int): String {
        val page = pageAt(index)
        page.loadContent()
        // Same preference the existing manual reader uses: the plain-text extractor for PDFs,
        // structured text for everything else.
        return (page as? PdfPage)?.extractText()
            ?: page.textContent()?.plainText
            ?: ""
    }

    /**
     * `document.pages[i]` rebuilds the whole page list on every access for an EPUB, which turns a book-wide
     * scan into O(pages^2). Going through a location avoids that.
     */
    private fun pageAt(index: Int): KitePage {
        val location = document.locationOf(index)
        return if (location != null) document.page(location) else document.pages[index]
    }

    companion object {

        /** Opens and fully lays out the file. Expensive for a large EPUB: call once, off the main thread. */
        suspend fun open(file: PlatformFile): DocumentSession {
            val bytes = withContext(Dispatchers.IO) { file.readBytes() }
            return withContext(Dispatchers.Default) {
                val format = formatOf(file)
                val doc: KiteDocument = when (format) {
                    BookFormat.EPUB -> EpubDocument.open(bytes)
                    BookFormat.PDF -> PdfDocument.open(bytes)
                }
                try {
                    DocumentSession(
                        fileName = file.name,
                        extension = file.extension.lowercase(),
                        format = format,
                        sizeBytes = bytes.size,
                        document = doc,
                        pageCount = doc.pageCount,
                        outline = flatten(doc, doc.outline, depth = 0),
                    )
                } catch (t: Throwable) {
                    throw t
                }
            }
        }

        fun formatOf(file: PlatformFile): BookFormat =
            when (file.extension.lowercase()) {
                "epub" -> BookFormat.EPUB
                else -> BookFormat.PDF
            }

        private fun flatten(doc: KiteDocument, items: List<KiteOutlineItem>, depth: Int): List<OutlineEntry> {
            val out = ArrayList<OutlineEntry>()
            for (item in items) {
                out += OutlineEntry(depth, startPageOf(doc, item), item.title.trim())
                if (item.children.isNotEmpty()) out += flatten(doc, item.children, depth + 1)
            }
            return out
        }

        /** Null when the destination cannot be resolved, so the agent can see that it is unknown. */
        private fun startPageOf(doc: KiteDocument, item: KiteOutlineItem): Int? {
            item.pageIndex?.let { return it }
            item.target?.chapter?.let { chapterIndex ->
                if (chapterIndex in 0 until doc.chapterCount) {
                    var sum = 0
                    for (c in 0 until chapterIndex) sum += doc.pageCountIn(c)
                    return sum
                }
            }
            return null
        }
    }

    private fun String?.orNone(): String = this?.trim()?.takeIf { it.isNotEmpty() } ?: "(none)"
}