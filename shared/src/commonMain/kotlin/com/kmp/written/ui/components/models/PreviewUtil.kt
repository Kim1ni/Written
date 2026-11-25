package com.kmp.written.ui.components.models

import com.kmp.written.domain.models.AuthorInfo
import com.kmp.written.domain.models.AuthorInfoId
import com.kmp.written.domain.models.BookFormat
import com.kmp.written.domain.models.BookInfo
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.ChapterInfo
import com.kmp.written.domain.models.ChapterInfoId
import com.kmp.written.domain.models.TagInfo
import com.kmp.written.domain.models.TagInfoId
import com.kmp.written.ui.features.search.SearchFilter
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

object PreviewUtil {

    val sampleAuthors = List(50) {
        AuthorInfo(
            id = AuthorInfoId("author-$it"),
            name = "Author $it"
        )
    }

    val sampleAuthor1 = AuthorInfo(
        id = AuthorInfoId("author-1"),
        name = "James Islington"
    )

    val sampleAuthor2 = AuthorInfo(
        id = AuthorInfoId("author-2"),
        name = "Brandon Sanderson"
    )

    val sampleTags = List(20) {
        TagInfo(
            id = TagInfoId("tag-$it"),
            name = "tag-$it"
        )
    }

    val sampleTag1 = TagInfo(
        id = TagInfoId("tag-1"),
        name = "fantasy"
    )

    val sampleTag2 = TagInfo(
        id = TagInfoId("tag-2"),
        name = "fiction"
    )

    val sampleBooks = List(10) {
        BookInfo(
            id = BookInfoId("book-$it"),
            title = "Book $it",
            bookFilePath = "/path/to/book_$it.epub",
            coverFilePath = "https://example.com/cover$it.jpg",
            authors = listOf(sampleAuthor1),
            tags = listOf(sampleTag1, sampleTag2),
            format = BookFormat.EPUB,
            pageCount = 640,
            language = "en",
            importedAt = Clock.System.now(),
            isFavorite = true
        )
    }

    val sampleBook1 = BookInfo(
        id = BookInfoId("book-1"),
        title = "The Strength of the Few",
        bookFilePath = "/path/to/strength_of_the_few.epub",
        coverFilePath = "https://example.com/cover1.jpg",
        authors = listOf(sampleAuthor1),
        tags = listOf(sampleTag1, sampleTag2),
        format = BookFormat.EPUB,
        pageCount = 640,
        language = "en",
        importedAt = Clock.System.now(),
        isFavorite = true
    )

    val sampleBook2 = BookInfo(
        id = BookInfoId("book-2"),
        title = "The Will of the Many",
        bookFilePath = "/path/to/will_of_the_many.epub",
        coverFilePath = "https://example.com/cover2.jpg",
        authors = listOf(sampleAuthor1),
        tags = listOf(sampleTag1),
        format = BookFormat.EPUB,
        pageCount = 544,
        language = "en",
        importedAt = Clock.System.now(),
        isFavorite = false
    )

    val sampleBook3 = BookInfo(
        id = BookInfoId("book-3"),
        title = "Way of Kings",
        bookFilePath = "/path/to/way_of_kings.epub",
        coverFilePath = "https://example.com/cover3.jpg",
        authors = listOf(sampleAuthor2),
        tags = listOf(sampleTag1, sampleTag2),
        format = BookFormat.EPUB,
        pageCount = 1001,
        language = "en",
        importedAt = Clock.System.now(),
        isFavorite = true
    )

    val sampleChapters = List(10) {
        ChapterInfo(
            id = ChapterInfoId("ch-$it"),
            bookInfoId = BookInfoId("bk-1"),
            sourceStartPage = 26,
            sourceEndPage = 50,
            depth = 0,
            index = 1,
            title = "Chapter $it: The Tribute",
            summary = "Mr. and Mrs. Dursley, of number four, Privet Drive, were proud to say that they were perfectly normal, thank you very much. They were the last people you’d expect to be involved in anything strange or mysterious, because they just didn’t hold with such nonsense.",
            content = "",
            lastPlayedSentenceIndex = 0,
            playedDuration = 0.minutes,
            totalDuration = 32.minutes,
            isBookmarked = true
        )
    }

    val sampleAuthorFilter = SearchFilter.ByAuthorInfo(sampleAuthor1)
    val sampleTagFilter = SearchFilter.ByTagInfo(sampleTag1)
    val sampleFilterList = listOf(sampleAuthorFilter, sampleTagFilter)
}
