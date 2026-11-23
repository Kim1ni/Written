package com.kmp.written

import co.touchlab.kermit.Logger
import com.kmp.written.domain.models.VoiceInfo
import com.kmp.written.domain.models.VoiceInfoId
import com.kmp.written.domain.repositories.SettingsRepository
import com.kmp.written.domain.repositories.VoiceRepository
import com.kmp.written.domain.player.tts.TtsEngine
import io.github.jvoiceproject.piperjni.PiperJNI
import io.github.jvoiceproject.piperjni.PiperVoice
import io.github.jvoiceproject.piperjni.PiperVoiceConfig
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.absolutePath
import io.github.vinceglb.filekit.exists
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.io.path.Path

class JvmTtsEngine(
    private val settingsRepository: SettingsRepository,
    private val voiceRepository: VoiceRepository
) : TtsEngine {

    private val logger = Logger.withTag("JvmTtsEngine")
    private var piper: PiperVoice? = null
    private var currentLoadedPath: String? = null
    private var loadedVoiceId: VoiceInfoId? = null
    private var isLibraryLoaded = false
    private val initMutex = Mutex()

    private val _isInitializing = MutableStateFlow(false)
    override val isInitializing: StateFlow<Boolean> = _isInitializing.asStateFlow()

    override val isInitialized: Boolean
        get() = isLibraryLoaded && piper != null

    override suspend fun initialize() = withContext(Dispatchers.IO) {
        initMutex.withLock {
            if (!isLibraryLoaded) {
                try {
                    PiperJNI.loadLibrary()
                    isLibraryLoaded = true
                    logger.i { "PiperJNI native library loaded successfully." }
                } catch (e: Exception) {
                    logger.e(e) { "Failed to load PiperJNI native library" }
                    throw e
                }
            }

            val voiceInSettings = settingsRepository.getVoice().first()
            if (piper != null && loadedVoiceId == voiceInSettings.id) {
                return@withContext
            }

            _isInitializing.value = true
            try {
                loadVoiceModel(voiceInSettings)
            } finally {
                _isInitializing.value = false
            }
        }
    }

    private suspend fun ensureVoiceFilesAvailable(voice: VoiceInfo): Pair<PlatformFile, PlatformFile> {
        var currentVoice = voiceRepository.observeVoice(voice.id).first() ?: voice
        if (!currentVoice.downloadFinished() || currentVoice.modelFilePath.isBlank()) {
            logger.i { "Voice files not found for '${voice.name}'. Triggering download..." }
            voiceRepository.downloadVoice(voice)

            currentVoice = voiceRepository.observeVoice(voice.id)
                .first { it != null && it.downloadFinished() }
                ?: throw IllegalStateException("Failed to download voice '${voice.name}'")
        }

        val modelFile = PlatformFile(currentVoice.modelFilePath)
        val configFile = PlatformFile(currentVoice.configFilePath)

        if (!modelFile.exists() || !configFile.exists()) {
            throw IllegalStateException("Downloaded voice files missing on disk for '${voice.name}'")
        }
        return Pair(modelFile, configFile)
    }

    private suspend fun loadVoiceModel(voice: VoiceInfo) {
        val (modelFile, configFile) = ensureVoiceFilesAvailable(voice)
        val modelFilePath = modelFile.absolutePath()

        if (currentLoadedPath == modelFilePath && piper != null) {
            return
        }

        piper?.close()
        currentLoadedPath = null
        loadedVoiceId = null

        val config = PiperVoiceConfig(Path(modelFile.absolutePath()))
            .withConfigPath(Path(configFile.absolutePath()))
            .withSpeakerId(0)

        piper = PiperJNI.loadVoice(config)
        currentLoadedPath = modelFilePath
        loadedVoiceId = voice.id
    }

    override suspend fun synthesize(
        text: String
    ): Pair<ByteArray, Int> = withContext(Dispatchers.IO) {
        val voiceInSettings = settingsRepository.getVoice().first()
        if (!isInitialized || loadedVoiceId != voiceInSettings.id) {
            initialize()
        }

        val speed = settingsRepository.getSpeed().first()
        val voice = piper ?: throw IllegalStateException("Piper voice model is not loaded.")

        val options = voice.options
            .withLengthScale(if (speed > 0f) 1.0f / speed else 1.0f)

        val pcmShorts = voice.textToAudio(text, options)
        val sampleRate = voice.sampleRate

        val pcmBytes = ByteArray(pcmShorts.size * 2)
        ByteBuffer.wrap(pcmBytes)
            .order(ByteOrder.LITTLE_ENDIAN)
            .asShortBuffer()
            .put(pcmShorts)

        Pair(pcmBytes, sampleRate)
    }

    override suspend fun stop() = withContext(Dispatchers.IO) {
        initMutex.withLock {
            piper?.close()
            piper = null
            currentLoadedPath = null
            loadedVoiceId = null
        }
    }
}
