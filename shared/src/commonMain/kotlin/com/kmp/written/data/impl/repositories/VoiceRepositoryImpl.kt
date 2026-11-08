package com.kmp.written.data.impl.repositories

import com.kmp.written.data.database.daos.VoiceDao
import com.kmp.written.data.database.entities.Voice
import com.kmp.written.data.impl.downloader.OnnxMetadataInjector
import com.kmp.written.domain.downloader.DownloadSpec
import com.kmp.written.domain.downloader.DownloadState
import com.kmp.written.domain.downloader.FileDownloader
import com.kmp.written.domain.models.VoiceInfo
import com.kmp.written.domain.models.VoiceInfoId
import com.kmp.written.domain.models.toDomain
import com.kmp.written.domain.models.toEntity
import com.kmp.written.domain.repositories.VoiceRepository
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.absolutePath
import io.github.vinceglb.filekit.delete
import io.github.vinceglb.filekit.exists
import io.github.vinceglb.filekit.readString
import io.github.vinceglb.filekit.resolve
import io.github.vinceglb.filekit.size
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class VoiceRepositoryImpl(
    private val storageDir: String,
    private val defaultVoices: List<VoiceInfo> = emptyList(),
    private val downloader: FileDownloader,
    private val voiceDao: VoiceDao
) : VoiceRepository {

    private val downloadJobs = mutableMapOf<VoiceInfoId, Job>()
    private val coroutineScope = CoroutineScope(Dispatchers.IO)

    override fun observeVoice(voiceId: VoiceInfoId): Flow<VoiceInfo?> {
        return voiceDao.observeVoice(voiceId).map { entity ->
            if (entity == null) return@map null
            val domain = entity.toDomain()
            if (domain.downloadFinished() && !isVoiceValidOnDisk(entity.modelFilePath, entity.configFilePath)) {
                coroutineScope.launch {
                    voiceDao.upsertDownloadProgress(entity.id, 0L, 0L)
                }
                domain.copy(downloadedBytes = 0L)
            } else {
                domain
            }
        }
    }

    override fun observeVoices(): Flow<List<VoiceInfo>> {
        return voiceDao.observeVoices().map { list ->
            if (list.isEmpty() && defaultVoices.isNotEmpty()) {
                coroutineScope.launch {
                    voiceDao.upsertVoices(defaultVoices.map { it.toEntity() })
                }
            }
            list.map { entity ->
                val voiceInfo = entity.toDomain()
                if (voiceInfo.downloadFinished() && !isVoiceValidOnDisk(entity.modelFilePath, entity.configFilePath)) {
                    coroutineScope.launch {
                        voiceDao.upsertDownloadProgress(entity.id, 0L, 0L)
                    }
                    voiceInfo.copy(downloadedBytes = 0L)
                } else {
                    voiceInfo
                }
            }
        }
    }

    override suspend fun downloadVoice(voice: VoiceInfo) {
        cancelVoiceDownload(voice)

        val (targetDir, _, _) = resolveLocalPaths(voice.id)

        val job = coroutineScope.launch {
            downloader.downloadFilesAtomic(
                files = listOf(
                    DownloadSpec(
                        url = voice.modelUrl,
                        relativeFileName = MODEL_FILE_NAME,
                        weight = 0.9f
                    ),
                    DownloadSpec(
                        url = voice.configUrl,
                        relativeFileName = CONFIG_FILE_NAME,
                        weight = 0.1f
                    )
                ),
                targetDirectory = targetDir.absolutePath()
            ).collect { state ->
                when (state) {
                    is DownloadState.Downloading -> {
                        voiceDao.upsertDownloadProgress(
                            id = voice.id,
                            downloadedBytes = state.bytesDownloaded,
                            totalDownloadableBytes = state.totalDownloadableBytes
                        )
                    }

                    is DownloadState.Downloaded -> {
                        val downloadsRootDir = PlatformFile(state.destinationPath)
                        OnnxMetadataInjector.processPiperModelDir(downloadsRootDir)

                        val downloadedModel = downloadsRootDir.resolve(MODEL_FILE_NAME)
                        val downloadedConfig = downloadsRootDir.resolve(CONFIG_FILE_NAME)

                        val totalBytes = downloadedModel.size() + downloadedConfig.size()

                        voiceDao.upsertVoice(
                            Voice(
                                id = voice.id,
                                name = voice.name,
                                description = voice.description,
                                modelUrl = voice.modelUrl,
                                configUrl = voice.configUrl,
                                modelFilePath = downloadedModel.absolutePath(),
                                configFilePath = downloadedConfig.absolutePath(),
                                downloadedBytes = totalBytes,
                                totalDownloadableBytes = totalBytes
                            )
                        )
                        downloadJobs.remove(voice.id)
                    }

                    is DownloadState.Error -> {
                        cancelVoiceDownload(voice)
                        deleteLocalPaths(targetDir)
                        throw Exception(state.message)
                    }

                    else -> {}
                }
            }
        }

        downloadJobs[voice.id] = job
    }

    override suspend fun cancelVoiceDownload(voice: VoiceInfo) {
        downloadJobs[voice.id]?.cancel()
        downloadJobs.remove(voice.id)
        voiceDao.upsertDownloadProgress(voice.id, 0L, 0L)
    }

    override suspend fun deleteVoice(voice: VoiceInfo) {
        cancelVoiceDownload(voice)
        voiceDao.deleteVoice(voice.id)

        val (targetDir, _, _) = resolveLocalPaths(voice.id)
        deleteLocalPaths(targetDir)
    }

    private suspend fun isVoiceValidOnDisk(modelFilePath: String?, configFilePath: String?): Boolean {
        if (modelFilePath.isNullOrBlank() || configFilePath.isNullOrBlank()) return false
        val modelFile = PlatformFile(modelFilePath)
        val configFile = PlatformFile(configFilePath)

        if (!modelFile.exists() || modelFile.size() < 1000L) return false
        if (!configFile.exists() || configFile.size() < 50L) return false

        return try {
            val text = configFile.readString()
            text.contains("phoneme_id_map")
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun deleteLocalPaths(targetDir: PlatformFile) {
        if (targetDir.exists()) {
            targetDir.resolve(MODEL_FILE_NAME).delete()
            targetDir.resolve(CONFIG_FILE_NAME).delete()
            targetDir.delete()
        }
    }

    private fun resolveLocalPaths(voiceId: VoiceInfoId): Triple<PlatformFile, String, String> {
        val relativeVoiceFolder = "voices/${voiceId.value}"
        val targetDir = PlatformFile(storageDir).resolve(relativeVoiceFolder)

        val relativeModelPath = "$relativeVoiceFolder/$MODEL_FILE_NAME"
        val relativeConfigFile = "$relativeVoiceFolder/$CONFIG_FILE_NAME"

        return Triple(targetDir, relativeModelPath, relativeConfigFile)
    }

    companion object {
        private const val MODEL_FILE_NAME = "model.onnx"
        private const val CONFIG_FILE_NAME = "config.json"
    }
}