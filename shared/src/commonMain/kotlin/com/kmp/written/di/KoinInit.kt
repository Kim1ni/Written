package com.kmp.written.di

import com.kmp.written.data.impl.downloader.FileDownloaderImpl
import com.kmp.written.data.metadata.ManualBookMetadataReaderImpl
import com.kmp.written.data.metadata.curator.AudiobookCuratorReader
import com.kmp.written.data.metadata.curator.FallbackBookMetadataReader
import com.kmp.written.domain.downloader.FileDownloader
import com.kmp.written.domain.metadata.BookMetadataReader
import com.kmp.written.domain.player.ChapterPlayer
import com.kmp.written.domain.player.ChapterPlayerImpl
import com.kmp.written.domain.player.pipeline.TtsAudioPipeline
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.includes
import org.koin.dsl.module
import com.kmp.written.domain.usecases.ImportBookUseCase

val downloadModule = module {
    singleOf(::TtsAudioPipeline)
    singleOf(::FileDownloaderImpl) { bind<FileDownloader>() }
}

//val metadataModule = module {
//    singleOf(::ManualBookMetadataReaderImpl) { bind<BookMetadataReader>() }
//}
val metadataModule = module {
    single<BookMetadataReader> {
        FallbackBookMetadataReader(
            primary = AudiobookCuratorReader(
                llmModel = get(),
                promptExecutor = get(),
                authorRepository = get(),
                tagRepository = get(),
            ),
            fallback = ManualBookMetadataReaderImpl(),
        )
    }
}

expect val platformModule: Module

val playerModule = module {
    singleOf(::ChapterPlayerImpl) { bind<ChapterPlayer>() }
}

val useCaseModule = module {
    singleOf(::ImportBookUseCase)
}

fun initKoin(config: KoinAppDeclaration? = null) {
    if (GlobalContext.getOrNull() == null) {
        startKoin {
            includes(config)
            modules(
                platformModule,
                aiModule,
                databaseModule,
                downloadModule,
                metadataModule,
                networkModule,
                repositoriesModule,
                playerModule,
                useCaseModule,
                uiModule
            )
        }
    }
}