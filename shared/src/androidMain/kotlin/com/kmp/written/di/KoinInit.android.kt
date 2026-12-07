package com.kmp.written.di

import androidx.media3.common.Player
import com.kmp.written.AndroidAudioSink
import com.kmp.written.AndroidSentenceSplitter
import com.kmp.written.AndroidTtsEngine
import com.kmp.written.WrittenSimpleBasePlayer
import com.kmp.written.domain.player.audio.AudioSink
import com.kmp.written.domain.player.pipeline.SentenceSplitter
import com.kmp.written.domain.player.tts.TtsEngine
import com.kmp.written.getDataStore
import com.kmp.written.getDatabaseBuilder
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

actual val platformModule = module {

    single { getDatabaseBuilder(androidContext()) }
    single { getDataStore(androidContext()) }

    singleOf(::AndroidTtsEngine) { bind<TtsEngine>() }
    singleOf(::AndroidAudioSink) { bind<AudioSink>() }
    singleOf(::AndroidSentenceSplitter) { bind<SentenceSplitter>() }
    singleOf(::WrittenSimpleBasePlayer) { bind<Player>() }

}
