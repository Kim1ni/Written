package com.kmp.written.di

import com.kmp.written.data.repositories.AuthorRepositoryImpl
import com.kmp.written.data.repositories.BookRepositoryImpl
import com.kmp.written.data.repositories.ChapterRepositoryImpl
import com.kmp.written.data.repositories.QueueRepositoryImpl
import com.kmp.written.data.repositories.SettingsRepositoryImpl
import com.kmp.written.data.repositories.TagRepositoryImpl
import com.kmp.written.data.repositories.VoiceRepositoryImpl
import com.kmp.written.domain.repositories.AuthorRepository
import com.kmp.written.domain.repositories.BookRepository
import com.kmp.written.domain.repositories.ChapterRepository
import com.kmp.written.domain.repositories.QueueRepository
import com.kmp.written.domain.repositories.SettingsRepository
import com.kmp.written.domain.repositories.TagRepository
import com.kmp.written.domain.repositories.VoiceRepository
import com.kmp.written.domain.tts.models.DefaultVoices
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.absolutePath
import io.github.vinceglb.filekit.filesDir
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val repositoriesModule = module {
    singleOf(::AuthorRepositoryImpl) { bind<AuthorRepository>() }
    singleOf(::BookRepositoryImpl) { bind<BookRepository>() }
    singleOf(::ChapterRepositoryImpl) { bind<ChapterRepository>() }
    singleOf(::QueueRepositoryImpl) { bind<QueueRepository>() }
    singleOf(::TagRepositoryImpl) { bind<TagRepository>() }
    single<VoiceRepository> {
        VoiceRepositoryImpl(
            voiceDao = get(),
            downloader = get(),
            storageDir = try { FileKit.filesDir.absolutePath() } catch (_: Throwable) { "" },
            defaultVoices = DefaultVoices.voices
        )
    }
    singleOf(::SettingsRepositoryImpl) { bind<SettingsRepository>() }
}
