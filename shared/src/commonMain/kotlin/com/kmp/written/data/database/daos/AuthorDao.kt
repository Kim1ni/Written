package com.kmp.written.data.database.daos

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import com.kmp.written.data.database.entities.Author
import com.kmp.written.data.database.entities.BookAuthorCrossRef
import com.kmp.written.data.database.entities.BookWithDetails
import com.kmp.written.domain.models.AuthorInfoId
import kotlinx.coroutines.flow.Flow

@Dao
abstract class AuthorDao {

    @Query("""
        SELECT * 
        FROM authors 
        ORDER BY name ASC
    """)
    abstract fun authors(): Flow<List<Author>>

    @Query("""
        SELECT * 
        FROM authors 
        WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name)) 
        LIMIT 1
    """)
    abstract suspend fun authorByName(name: String): Author?

    @Transaction
    @Query("""
        SELECT * 
        FROM books 
        INNER JOIN book_authors 
        ON books.id = book_authors.bookId 
        WHERE book_authors.authorId = :authorId
        ORDER BY books.title ASC
    """)
    abstract fun booksByAuthor(authorId: AuthorInfoId): Flow<List<BookWithDetails>>

    @Upsert
    abstract suspend fun upsertAuthor(author: Author)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun addAuthorToBook(crossRef: BookAuthorCrossRef)

    @Query("""
        DELETE FROM book_authors 
        WHERE bookId = :bookId AND authorId = :authorId
    """)
    abstract suspend fun removeAuthorFromBook(bookId: com.kmp.written.domain.models.BookInfoId, authorId: AuthorInfoId)

    @Query("""
        DELETE FROM authors 
        WHERE id = :authorId
     """)
    abstract suspend fun deleteAuthor(authorId: AuthorInfoId)

}
