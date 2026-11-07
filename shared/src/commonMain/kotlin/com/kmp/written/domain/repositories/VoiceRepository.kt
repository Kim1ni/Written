package com.kmp.written.domain.repositories

import com.kmp.written.domain.models.VoiceInfo
import com.kmp.written.domain.models.VoiceInfoId
import kotlinx.coroutines.flow.Flow

interface VoiceRepository {

    fun observeVoice(voiceId: VoiceInfoId): Flow<VoiceInfo?>

    fun observeVoices(): Flow<List<VoiceInfo>>

    suspend fun downloadVoice(voice: VoiceInfo)

    suspend fun cancelVoiceDownload(voice: VoiceInfo)

    suspend fun deleteVoice(voice: VoiceInfo)
}
