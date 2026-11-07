package com.kmp.written.domain.tts

import com.kmp.written.domain.tts.models.TtsConfig

interface TtsEngine {

    /**
     * Whether model is initialized
     */
    val isInitialized: Boolean

    /**
     * Initialize model for Tts generation
     */
    suspend fun initialize()


    /**
     * Generate audio as [ByteArray] and sample rate as [Int] for one sentence (for now)
     */
    suspend fun synthesize(text: String, ttsConfig: TtsConfig): Pair<ByteArray, Int>

    /**
     * Stop Tts generation
     */
    suspend fun stop()

}