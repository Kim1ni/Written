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
     * Extracts attributes of a file that are worth storing
     */
    suspend fun getBookMetadata(bookId: BookInfoId, file: PlatformFile): BookMetadata

    /**
     * Extracts chapters directly from document outline / bookmarks
     */
    suspend fun getBookChapters(bookId: BookInfoId, file: PlatformFile): List<ChapterInfo>

}
