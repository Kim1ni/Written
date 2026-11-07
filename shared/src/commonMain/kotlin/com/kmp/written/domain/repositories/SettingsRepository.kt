package com.kmp.written.domain.repositories

import com.kmp.written.domain.models.VoiceInfo
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {

    suspend fun setVoice(voiceInfo: VoiceInfo)

    suspend fun getVoice(): Flow<VoiceInfo>

    suspend fun setSpeed(speed: Float)

    suspend fun getSpeed(): Flow<Float>

}