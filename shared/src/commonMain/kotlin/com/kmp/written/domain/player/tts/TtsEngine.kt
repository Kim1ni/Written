package com.kmp.written.domain.player.tts

import kotlinx.coroutines.flow.StateFlow

interface TtsEngine {

    /**
     * Whether model is initialized
     */
    val isInitialized: Boolean

    /**
     * Emits true when the engine is loading libraries, downloading, or initializing voice models.
     */
    val isInitializing: StateFlow<Boolean>

    /**
     * Initialize model for TTS generation
     */
    suspend fun initialize()

    /**
     * Generate audio as [ByteArray] and sample rate as [Int] for one sentence
     */
    suspend fun synthesize(text: String): Pair<ByteArray, Int>

    /**
     * Stop TTS generation
     */
    suspend fun stop()

}
