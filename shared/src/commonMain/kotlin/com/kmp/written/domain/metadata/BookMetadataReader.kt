package com.kmp.written.domain.metadata

import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.ChapterInfo
import io.github.vinceglb.filekit.PlatformFile
import kotlinx.coroutines.flow.Flow

interface BookMetadataReader {

    /**
     * Flow of extraction progress events during book metadata and chapter processing
     */
    val progress: Flow<MetadataExtractionProgress>

    /**
     * Reads a book file and extracts both metadata and chapters in a single pass
     */
    suspend fun readBook(bookId: BookInfoId, file: PlatformFile): Pair<BookMetadata, List<ChapterInfo>>

}
