package com.kmp.written.data.database.daos

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.kmp.written.data.database.entities.Voice
import com.kmp.written.domain.models.VoiceInfoId
import kotlinx.coroutines.flow.Flow

@Dao
interface VoiceDao {

    @Query("""
        SELECT * 
        FROM voices
        ORDER BY name 
        COLLATE NOCASE ASC
    """)
    fun observeVoices(): Flow<List<Voice>>

    @Query("""
        SELECT * 
        FROM voices 
        WHERE id = :id
    """)
    fun observeVoice(id: VoiceInfoId): Flow<Voice?>

    @Upsert
    suspend fun upsertVoice(voice: Voice)

    @Upsert
    suspend fun upsertVoices(voices: List<Voice>)

    @Query("""
        UPDATE voices
        SET downloadedBytes = :downloadedBytes,
            totalDownloadableBytes = :totalDownloadableBytes
        WHERE id = :id
    """)
    suspend fun upsertDownloadProgress(
        id: VoiceInfoId,
        downloadedBytes: Long,
        totalDownloadableBytes: Long
    )

    @Query("DELETE FROM voices WHERE id = :id")
    suspend fun deleteVoice(id: VoiceInfoId)
}
