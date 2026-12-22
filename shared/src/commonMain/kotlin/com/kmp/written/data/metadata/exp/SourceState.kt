package com.kmp.written.data.metadata.exp

data class ArtefactImage (
    val pageIndex: Int,
    val ref: String,
    val altText: String
)

data class ArtefactLink (
    val pageIndex: Int,
    val ref: String
)

data class SourceHeading(
    val level: Int,
    val text: String
)

/**
 * Used to extract document artefacts like URLs and images.
 */
interface Artefactable {

    /**
     * Cover
     */
    suspend fun cover(): String?

    /**
     * Images embedded in the document, [pageIndex] to URL and alt text.
     */
    suspend fun images(pageIndex: Int): List<ArtefactImage>

    /**
     * Images embedded in the document, [fromPage]..[toPage] to URL and alt text.
     */
    suspend fun images(fromPage: Int, toPage: Int): List<ArtefactImage>

    /**
     * Website links on page [pageIndex]
     */
    suspend fun links(pageIndex: Int): List<ArtefactLink>

    /**
     * Reads the embedded URLs for the document.
     */
    suspend fun links(fromPage: Int, toPage: Int): List<ArtefactLink>

}

/**
 * Exposes descriptive and structural information about a document source.
 */
interface Inspectable {

    /**
     * Headings the file itself declares on a 0-based [pageIndex] (tagged PDF structure, EPUB h1..h6).
     */
    suspend fun headings(pageIndex: Int): List<SourceHeading>

//    /**
//     * Table of contents / hierarchical outline entries for the document.
//     */
//    suspend fun outline(): List<SourceOutlineEntry>
//
//    /**
//     * Embedded metadata describing the document.
//     */
//    suspend fun metadata(): SourceMetadata
}

/**
 * Anything that can be read.
 */
interface Readable {

    /**
     * Concatenates extracted text across an inclusive page range([fromPage]..[toPage]),
     * skipping blank pages and joining non-empty pages with blank lines.
     */
    suspend fun read(fromPage: Int, toPage: Int): String

    /**
     * Extracts the text for a single 0-based page using the [pageIndex].
     */
    suspend fun read(pageIndex: Int): String

}

data class PageTextLength(
    val pageIndex: Int,
    val charCount: Int
)

/**
 * Anything that can be measured.
 */
interface Measurable {


    suspend fun textLength(fromPage: Int, toPage: Int): List<PageTextLength>

}

data class SearchMatch(
    val pageIndex: Int,
    val line: String,
)

data class SearchResult(
    val matches: List<SearchMatch>,
    val fromPage: Int,
    val toPage: Int,
    val lastScannedPage: Int,
    val stoppedAtLimit: Boolean,
)

/**
 * Anything that can be searched.
 */
interface Searchable {
    /**
     * Scans pages [fromPage]..[toPage] (-1 = last page) line by line and
     * returns [SearchMatch]es for every line accepted by [matches], stopping
     * at [maxResults] for the complete list of [SearchResult]s.
     */
    suspend fun find(
        fromPage: Int,
        toPage: Int,
        maxResults: Int,
        matches: (String) -> Boolean
    ): SearchResult
}

interface Validatable {

    /**
     * Throws an exception if [pageIndex] is out of range.
     */
    fun requirePage(pageIndex: Int, argName: String = "pageIndex")

}

data class SourceOutlineEntry(
    val depth: Int,
    val pageIndex: Int?,
    val title: String
)

interface SourceState:
    Artefactable, Inspectable, Measurable,
    Readable, Searchable, Validatable {

    val id: String
    val embeddedTitle: String?
    val title: String
    val authors: List<String>
    val language: String
    val pageCount: Int
    val outline: List<SourceOutlineEntry>
    val sizeBytes: Int
    val technicalMetadata: Map<String, String>

    fun close()

}