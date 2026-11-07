package com.kmp.written

import androidx.room3.Room
import androidx.room3.RoomDatabase
import com.kmp.written.data.database.AppDatabase
import java.io.File

fun getDatabaseBuilder(): RoomDatabase.Builder<AppDatabase> {
    val dbFile = File(
        System.getProperty("java.io.tmpdir"),
        AppDatabase.APP_DATABASE_NAME
    )
    return Room.databaseBuilder<AppDatabase>(
        name = dbFile.absolutePath,
    )
}