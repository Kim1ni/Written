package com.kmp.written.data.database.daos

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import com.kmp.written.data.database.entities.Author
import com.kmp.written.data.database.entities.Book
import com.kmp.written.data.database.entities.BookAuthorCrossRef
import com.kmp.written.data.database.entities.BookTagCrossRef
import com.kmp.written.data.database.entities.BookWithDetails
import com.kmp.written.data.database.entities.Tag
import com.kmp.written.domain.models.AuthorInfoId
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.ChapterInfoId
import com.kmp.written.domain.models.CollectionInfoId
import com.kmp.written.domain.models.TagInfoId
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

@Dao
abstract class BookDao {

    @Transaction
    @Query("""
        SELECT * 
        FROM books 
        WHERE id = :id
    """)
    abstract fun book(id: BookInfoId): Flow<BookWithDetails?>

    @Transaction
    @Query("""
        SELECT * 
        FROM books 
        ORDER BY title ASC
    """)
    abstract fun books(): Flow<List<BookWithDetails>>

    @Transaction
    @Query("""
        SELECT * 
        FROM books 
        ORDER BY COALESCE(lastPlayedAt, importedAt) DESC
        LIMIT :limit
    """)
    abstract fun recentlyPlayedBooks(limit: Int = 8): Flow<List<BookWithDetails>>

    @Transaction
    @Query("""
        SELECT * 
        FROM books 
        WHERE title LIKE '%' || :query || '%'
        ORDER BY title ASC
    """)
    abstract fun searchBooks(query: String): Flow<List<BookWithDetails>>

    @Transaction
    @Query("""
        SELECT b.* FROM books b
        INNER JOIN book_authors ba ON b.id = ba.bookId
        WHERE ba.authorId = :authorId AND b.title LIKE '%' || :query || '%'
        ORDER BY b.title ASC
    """)
    abstract fun searchBooksByAuthor(authorId: AuthorInfoId, query: String): Flow<List<BookWithDetails>>

    @Transaction
    @Query("""
        SELECT b.* FROM books b
        INNER JOIN book_tags bt ON b.id = bt.bookId
        WHERE bt.tagId = :tagId AND b.title LIKE '%' || :query || '%'
        ORDER BY b.title ASC
    """)
    abstract fun searchBooksByTag(tagId: TagInfoId, query: String): Flow<List<BookWithDetails>>

    @Transaction
    @Query("""
        SELECT b.* FROM books b
        INNER JOIN collection_books cb ON b.id = cb.bookId
        WHERE cb.collectionId = :collectionId AND b.title LIKE '%' || :query || '%'
        ORDER BY b.title ASC
    """)
    abstract fun searchBooksByCollection(collectionId: CollectionInfoId, query: String): Flow<List<BookWithDetails>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun addBook(book: Book)

    @Query("SELECT * FROM books WHERE bookFilePath = :path LIMIT 1")
    abstract suspend fun bookByPath(path: String): Book?

    @Upsert
    abstract suspend fun upsertAuthor(author: Author)

    @Upsert
    abstract suspend fun upsertTag(tag: Tag)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun addAuthorToBook(crossRef: BookAuthorCrossRef)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun addTagToBook(crossRef: BookTagCrossRef)

    @Transaction
    open suspend fun addBookWithDetails(
        book: Book,
        authors: List<Author>,
        tags: List<Tag>
    ) {
        addBook(book)
        authors.forEach { author ->
            upsertAuthor(author)
            addAuthorToBook(BookAuthorCrossRef(bookId = book.id, authorId = author.id))
        }
        tags.forEach { tag ->
            upsertTag(tag)
            addTagToBook(BookTagCrossRef(bookId = book.id, tagId = tag.id))
        }
    }

    @Query("""
        DELETE FROM books 
        WHERE id = :bookId
    """)
    abstract suspend fun deleteBook(bookId: BookInfoId)

    @Query("""
        UPDATE books 
        SET isFavorite = 1 
        WHERE id = :bookId
    """)
    abstract suspend fun favoriteBook(bookId: BookInfoId)

    @Query("""
        UPDATE books 
        SET isFavorite = 0 
        WHERE id = :bookId
    """)
    abstract suspend fun unfavoriteBook(bookId: BookInfoId)

    @Query("""
        UPDATE books 
        SET isFavorite = NOT 
        isFavorite 
        WHERE id = :bookId
    """)
    abstract suspend fun toggleBookMadeFavorite(bookId: BookInfoId)

    @Query("""
        UPDATE books 
        SET lastPlayedAt = :playedAt,
            lastPlayedChapterId = :chapterId
        WHERE id = :bookId
    """)
    abstract suspend fun updateBookLastPlayed(bookId: BookInfoId, chapterId: ChapterInfoId, playedAt: Instant)

    @Query("""
        UPDATE books 
        SET title = :title,
            language = :language
        WHERE id = :bookId
    """)
    abstract suspend fun updateBookDetails(bookId: BookInfoId, title: String, language: String)

}