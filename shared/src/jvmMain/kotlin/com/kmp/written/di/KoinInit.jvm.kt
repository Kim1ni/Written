package com.kmp.written.di

import com.kmp.written.JvmAudioSink
import com.kmp.written.JvmSentenceSplitter
import com.kmp.written.JvmTtsEngine
import com.kmp.written.domain.player.audio.AudioSink
import com.kmp.written.domain.player.pipeline.SentenceSplitter
import com.kmp.written.domain.player.tts.TtsEngine
import com.kmp.written.getDataStore
import com.kmp.written.getDatabaseBuilder
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

actual val platformModule = module {

    single { getDatabaseBuilder() }
    single { getDataStore() }

    singleOf(::JvmTtsEngine) { bind<TtsEngine>() }
    singleOf(::JvmAudioSink) { bind<AudioSink>() }
    singleOf(::JvmSentenceSplitter) { bind<SentenceSplitter>() }

}