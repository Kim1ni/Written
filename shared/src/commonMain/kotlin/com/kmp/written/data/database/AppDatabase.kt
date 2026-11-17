package com.kmp.written.data.database

import androidx.room3.ColumnTypeConverters
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.kmp.written.data.database.daos.AuthorDao
import com.kmp.written.data.database.daos.BookDao
import com.kmp.written.data.database.daos.ChapterDao
import com.kmp.written.data.database.daos.CollectionDao
import com.kmp.written.data.database.daos.QueueDao
import com.kmp.written.data.database.daos.TagDao
import com.kmp.written.data.database.daos.VoiceDao
import com.kmp.written.data.database.entities.Author
import com.kmp.written.data.database.entities.Book
import com.kmp.written.data.database.entities.BookAuthorCrossRef
import com.kmp.written.data.database.entities.BookTagCrossRef
import com.kmp.written.data.database.entities.Chapter
import com.kmp.written.data.database.entities.ChapterContent
import com.kmp.written.data.database.entities.ChapterProgress
import com.kmp.written.data.database.entities.CollectionBookCrossRef
import com.kmp.written.data.database.entities.CollectionEntity
import com.kmp.written.data.database.entities.QueueItem
import com.kmp.written.data.database.entities.Tag
import com.kmp.written.data.database.entities.Voice
import kotlinx.coroutines.Dispatchers

@Database(
    entities = [
        Author::class,
        Book::class,
        BookAuthorCrossRef::class,
        BookTagCrossRef::class,
        Chapter::class,
        ChapterContent::class,
        ChapterProgress::class,
        CollectionEntity::class,
        CollectionBookCrossRef::class,
        QueueItem::class,
        Tag::class,
        Voice::class
    ],
    version = 2,
    exportSchema = false
)
@ColumnTypeConverters(RoomTypeConverters::class)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun authorDao(): AuthorDao
    abstract fun bookDao(): BookDao
    abstract fun chapterDao(): ChapterDao
    abstract fun collectionDao(): CollectionDao
    abstract fun queueDao(): QueueDao
    abstract fun tagDao(): TagDao
    abstract fun voiceDao(): VoiceDao

    companion object {
        const val APP_DATABASE_NAME = "written.db"

        fun getRoomDatabase(
            builder: Builder<AppDatabase>
        ) : AppDatabase {
            return builder
                .setDriver(BundledSQLiteDriver())
                .setQueryCoroutineContext(Dispatchers.IO)
                .fallbackToDestructiveMigration(true)
                .build()
        }
    }
}

@Suppress("KotlinNoActualForExpect")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}