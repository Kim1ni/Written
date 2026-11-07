package com.kmp.written.data.metadata

import ai.koog.agents.core.tools.annotations.LLMDescription
import ai.koog.agents.core.tools.annotations.Tool
import ai.koog.agents.core.tools.reflect.ToolSet
import co.touchlab.kermit.Logger
import com.kmp.written.domain.models.BookFormat
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.repositories.AuthorRepository
import com.kmp.written.domain.repositories.TagRepository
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
import io.github.yuroyami.kitepdf.epub.EpubDocument
import io.github.yuroyami.kitepdf.epub.EpubPage
import io.github.yuroyami.kitepdf.skia.EpubPageRasterizer
import io.github.yuroyami.kitepdf.skia.PdfPageRasterizer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image

@LLMDescription("Tools for retrieving metadata and structure from an imported book document")
class BookMetadataToolset(
    private val authorRepository: AuthorRepository,
    private val tagRepository: TagRepository,
    private val file: PlatformFile
) : ToolSet {

    private val logger = Logger.withTag("BookMetadataToolset")

    private var doc: KiteDocument? = null

    private val pageTextCache = mutableMapOf<Int, String>()

    // First few non-empty lines of a page, trimmed
    private fun firstLines(text: String, count: Int): List<String> {
        return text.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(count)
    }

    private fun getCoverImage(document: KiteDocument): Image? {
        return try {
            if (document.pageCount > 0) {
                val firstPage = document.pages[0]
                firstPage.loadContent()
                when (document) {
                    is PdfDocument -> PdfPageRasterizer.renderToImage(firstPage as PdfPage)
                    is EpubDocument -> EpubPageRasterizer.renderToImage(firstPage as EpubPage)
                    else -> null
                }
            } else null
        } catch (t: Throwable) {
            null
        }
    }

    private suspend fun getOrOpenDocument(): KiteDocument {
        doc?.let { return it }
        logger.i { "Opening document: ${file.name} (${file.extension})" }
        val bytes = file.readBytes()
        val openedDoc = when (file.extension.lowercase()) {
            BookFormat.PDF.value -> PdfDocument.open(bytes)
            BookFormat.EPUB.value -> EpubDocument.open(bytes)
            else -> throw IllegalArgumentException("Unsupported file format: ${file.extension}")
        }
        doc = openedDoc
        logger.i { "Document opened successfully with ${openedDoc.pageCount} pages." }
        return openedDoc
    }

    private suspend fun getPageText(pageIndex: Int): String {
        val cached = pageTextCache[pageIndex]
        if (cached != null) return cached

        val page = getOrOpenDocument().pages[pageIndex]
        page.loadContent()
        val text = page.textContent()?.plainText ?: ""
        pageTextCache[pageIndex] = text
        return text
    }

    suspend fun storeCoverImage(bookId: BookInfoId, image: Image): String {
        val pngBytes = image.encodeToData(
            EncodedImageFormat.PNG,
        ) ?: throw IllegalArgumentException("Unable to encode cover image.")

        val coverFileName = "cover_image_${bookId.value}.png"

        val targetFile = FileKit.cacheDir.resolve(coverFileName)
        targetFile.write(pngBytes.bytes)
        return targetFile.absolutePath()
    }


    private fun Throwable.toErrorMessage(): String {
        return "Error: ${this.message}, caused by ${this.cause}"
    }

    private suspend fun runCatchingSafely(block: suspend () -> String): String =
        try { block() }
        catch (e: CancellationException) { throw e }
        catch (e: Throwable) { e.toErrorMessage() }


    @Tool
    @LLMDescription("Checks the document for a table of contents(outline)")
    suspend fun checkForOutline(): String =
        runCatchingSafely {
            val outline = getOrOpenDocument().outline
            if (outline.isEmpty())
                "Outline entries: None"
            else
                "Outline entries: ${outline.toString().take(6000)}"
        }

    @Tool
    @LLMDescription("Gets the number of chapters present in the document")
    suspend fun getChapterCount(): String =
        runCatchingSafely {
            val chapterCount = getOrOpenDocument().chapterCount
            "Chapters: $chapterCount"
        }

    @Tool
    @LLMDescription(
        "Returns metadata stored inside the file itself (title, author, subject, keywords, creator, producer). " +
                "Fields may be empty or junk such as software names or the file name."
    )
    suspend fun getEmbeddedMetadata(): String =
        runCatchingSafely {
            val document = getOrOpenDocument()
            if (document is PdfDocument) {
                val info = document.info
                buildString {
                    appendLine("title: ${info.title.toString().ifBlank { "(empty)" }}")
                    appendLine("author: ${info.author.toString().ifBlank { "(empty)" }}")
                    appendLine("subject: ${info.subject.toString().ifBlank { "(empty)" }}")
                    appendLine("keywords: ${info.keywords.toString().ifBlank { "(empty)" }}")
                }
            } else {
                // EPUB: fill in once you see what EpubDocument exposes
                "No embedded metadata available for this format"
            }
        }

    @Tool
    @LLMDescription("Gets the existing stored authors in the user's database to prevent duplicates.")
    suspend fun getExistingAuthors(): String =
        runCatchingSafely {
            val authors = authorRepository.authors().first().map { it.name }
            "Authors: ${authors.joinToString(", ")}"
        }

    @Tool
    @LLMDescription("Gets the existing stored tags in the user's database to prevent duplicates.")
    suspend fun getExistingTags(): String =
        runCatchingSafely {
            val tags = tagRepository.tags().first().map { it.name }
            "Tags: ${tags.joinToString(", ")}"
        }

    @Tool
    @LLMDescription("Returns page count of the document")
    suspend fun getPageCount(): String =
        runCatchingSafely {
            val pageCount = getOrOpenDocument().pageCount
            "Pages: $pageCount"
        }


    @Tool
    @LLMDescription(
        "Scans every page in code and returns candidate headings (Chapter, Part, Level, Prologue, numbered titles) " +
                "as 'pageIndex|line'. Also lists chapter numbers that are missing from the sequence and pages with no text. " +
                "Call this once instead of reading many pages."
    )
    suspend fun detectHeaders(): String =
        runCatchingSafely {
            val pageCount = getOrOpenDocument().pageCount
            val candidates = mutableListOf<String>()
            val chapterNumbers = mutableSetOf<Int>()
            val pagesWithoutText = mutableListOf<Int>()

            for (pageIndex in 0 until pageCount) {
                val lines = firstLines(getPageText(pageIndex), 4)

                if (lines.isEmpty()) {
                    pagesWithoutText.add(pageIndex)
                    continue
                }

                for (line in lines) {
                    val looksLikeHeading = KEYWORD_HEADING_REGEX.matches(line) || NUMBERED_HEADING_REGEX.matches(line)
                    if (looksLikeHeading) {
                        candidates.add("$pageIndex|${line.take(70)}")

                        val number = CHAPTER_NUMBER_PATTERN_REGEX.find(line)?.groupValues?.get(1)?.toIntOrNull()
                        if (number != null) chapterNumbers.add(number)

                        break // one heading per page is enough
                    }
                }
            }

            val missingNumbers = mutableListOf<Int>()
            if (chapterNumbers.isNotEmpty()) {
                for (number in chapterNumbers.min()..chapterNumbers.max()) {
                    if (number !in chapterNumbers) missingNumbers.add(number)
                }
            }

            buildString {
                appendLine("Scanned $pageCount pages. Heading candidates: ${candidates.size}")
                candidates.take(150).forEach { appendLine(it) }
                appendLine("Chapter numbers found: ${chapterNumbers.size}, missing from sequence: $missingNumbers")
                appendLine("Pages with no text (first 40): ${pagesWithoutText.take(40)}")
            }
        }

    @Tool
    @LLMDescription("Finds pages containing a line that matches a regex (case-insensitive). Returns up to 40 results as 'pageIndex|line'.")
    suspend fun findPagesMatching(
        @LLMDescription("A Kotlin regex, matched against single lines") pattern: String
    ): String =
        runCatchingSafely {
            val regex = Regex(pattern, RegexOption.IGNORE_CASE)
            val results = mutableListOf<String>()

            for (pageIndex in 0 until getOrOpenDocument().pageCount) {
                val matchingLine = getPageText(pageIndex).lines()
                    .map { it.trim() }
                    .firstOrNull { regex.containsMatchIn(it) }

                if (matchingLine != null) {
                    results.add("$pageIndex|${matchingLine.take(80)}")
                }
                if (results.size >= 40) break
            }

            if (results.isEmpty()) "No matches" else results.joinToString("\n")
        }

    @Tool
    @LLMDescription("Reads pages from startPageIndex to endPageIndex (0-indexed, inclusive). Maximum 6 pages per call, each cut to 1200 characters.")
    suspend fun readPages(
        @LLMDescription("First page index, 0-indexed") startPageIndex: Int,
        @LLMDescription("Last page index, inclusive") endPageIndex: Int
    ): String =
        runCatchingSafely {
            val pageCount = getOrOpenDocument().pageCount
            val from = startPageIndex.coerceIn(0, pageCount - 1)
            val to = endPageIndex.coerceIn(from, minOf(from + 5, pageCount - 1))

            val pages = mutableListOf<String>()
            for (pageIndex in from..to) {
                val text = getPageText(pageIndex).take(1200)
                pages.add("--- page $pageIndex ---\n" + text.ifBlank { "(no text)" })
            }
            pages.joinToString("\n\n")
        }

    @Tool
    @LLMDescription("Stores and gives you the information of where a cover image is stored given the book ID")
    suspend fun getCoverImagePath(
        @LLMDescription("The ID of the book with the cover image")
        id: String
    ): String =
        runCatchingSafely {
            val doc = getOrOpenDocument()

            val coverImage = getCoverImage(doc) ?: error { "Cover image extraction is not supported for this platform" }
            val coverPath = storeCoverImage(BookInfoId(id), coverImage)

            "Cover image path: $coverPath"
        }


    private companion object {
        val KEYWORD_HEADING_REGEX = Regex(
            """^(chapter|part|book|level|section|prologue|epilogue|introduction|preface|foreword|appendix)\b.{0,60}$""",
            RegexOption.IGNORE_CASE
        )
        val NUMBERED_HEADING_REGEX = Regex("""^\d{1,3}[.)]?\s+\p{Lu}[^.!?]{2,60}$""")
        val CHAPTER_NUMBER_PATTERN_REGEX = Regex("""^chapter\s+(\d{1,3})\b""", RegexOption.IGNORE_CASE)
    }
}