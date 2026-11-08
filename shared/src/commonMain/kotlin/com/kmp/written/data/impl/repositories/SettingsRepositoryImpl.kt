package com.kmp.written.data.impl.repositories

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.kmp.written.domain.models.VoiceInfo
import com.kmp.written.domain.models.VoiceInfoId
import com.kmp.written.domain.repositories.SettingsRepository
import com.kmp.written.domain.repositories.VoiceRepository
import com.kmp.written.domain.tts.models.DefaultVoices
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class SettingsRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
    private val voiceRepository: VoiceRepository
) : SettingsRepository {

    private companion object {
        val KEY_VOICE_ID = stringPreferencesKey("selected_voice_id")
        val KEY_SPEED = floatPreferencesKey("selected_speed")

        val DEFAULT_VOICE = DefaultVoices.LESSAC_MEDIUM
    }

    override suspend fun setVoice(voiceInfo: VoiceInfo) {
        dataStore.edit { preferences ->
            preferences[KEY_VOICE_ID] = voiceInfo.id.value
        }
    }

    override suspend fun getVoice(): Flow<VoiceInfo> {
        return combine(
            dataStore.data,
            voiceRepository.observeVoices()
        ) { preferences, voices ->
            val voiceId = preferences[KEY_VOICE_ID] ?: DEFAULT_VOICE.id.value
            val selectedVoice = voices.find { it.id.value == voiceId }

            if (selectedVoice != null && selectedVoice.downloadFinished()) {
                selectedVoice
            } else {
                val fallbackVoice = voices.find { it.downloadFinished() }
                fallbackVoice ?: selectedVoice ?: DEFAULT_VOICE
            }
        }
    }

    override suspend fun setSpeed(speed: Float) {
        dataStore.edit { preferences ->
            preferences[KEY_SPEED] = speed
        }
    }

    override suspend fun getSpeed(): Flow<Float> {
        return dataStore.data.map { preferences ->
            preferences[KEY_SPEED] ?: 1.0f
        }
    }
}
