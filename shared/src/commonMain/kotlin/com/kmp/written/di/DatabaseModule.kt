package com.kmp.written.di

import com.kmp.written.data.database.AppDatabase
import org.koin.dsl.module

val databaseModule = module {
    single {
        AppDatabase.getRoomDatabase(get())
    }

    single { get<AppDatabase>().authorDao() }
    single { get<AppDatabase>().bookDao() }
    single { get<AppDatabase>().chapterDao() }
    single { get<AppDatabase>().collectionDao() }
    single { get<AppDatabase>().queueDao() }
    single { get<AppDatabase>().tagDao() }
    single { get<AppDatabase>().voiceDao() }
}