package com.kmp.written.domain.usecases

import com.kmp.written.domain.metadata.BookMetadataReader
import com.kmp.written.domain.metadata.MetadataExtractionProgress
import com.kmp.written.domain.models.AuthorInfo
import com.kmp.written.domain.models.AuthorInfoId
import com.kmp.written.domain.models.BookInfo
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.TagInfo
import com.kmp.written.domain.models.TagInfoId
import com.kmp.written.domain.repositories.BookRepository
import com.kmp.written.domain.repositories.ChapterRepository
import io.github.vinceglb.filekit.PlatformFile
import kotlinx.coroutines.flow.Flow
import kotlin.time.Clock

class ImportBookUseCase(
    private val metadataReader: BookMetadataReader,
    private val bookRepository: BookRepository,
    private val chapterRepository: ChapterRepository,
) {
    val progress: Flow<MetadataExtractionProgress> = metadataReader.progress

    suspend fun importBook(file: PlatformFile): BookInfoId {
        val bookId = BookInfoId.generate()
        val metadata = metadataReader.getBookMetadata(
            bookId = bookId,
            file = file
        )
        val chapters = metadataReader.getBookChapters(
            bookId = bookId,
            file = file
        )

        val authors = metadata.authors.map { authorName ->
            AuthorInfo(
                id = AuthorInfoId.generate(),
                name = authorName
            )
        }

        val tags = metadata.tags.map { tagName ->
            TagInfo(
                id = TagInfoId.generate(),
                name = tagName
            )
        }

        val bookInfo = BookInfo(
            id = bookId,
            title = metadata.title,
            bookFilePath = metadata.filePath,
            coverFilePath = metadata.coverPath,
            authors = authors,
            tags = tags,
            format = metadata.format,
            pageCount = metadata.pageCount,
            language = metadata.language,
            importedAt = Clock.System.now(),
            isFavorite = false
        )

        bookRepository.addBook(bookInfo)
        if (chapters.isNotEmpty()) {
            chapterRepository.addChapters(chapters)
        }

        return bookId
    }
}
