package com.kmp.written.domain.player.tts.models

import com.kmp.written.domain.models.VoiceInfo

data class TtsConfig(
    val voiceInfo: VoiceInfo,
    val speed: Float
)
