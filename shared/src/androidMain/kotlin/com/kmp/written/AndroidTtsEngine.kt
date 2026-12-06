package com.kmp.written

import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.kmp.written.data.impl.downloader.OnnxMetadataInjector
import com.kmp.written.domain.models.VoiceInfoId
import com.kmp.written.domain.repositories.SettingsRepository
import com.kmp.written.domain.repositories.VoiceRepository
import com.kmp.written.domain.player.tts.TtsEngine
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.absolutePath
import io.github.vinceglb.filekit.filesDir
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import written.shared.generated.resources.Res
import java.io.File
import java.util.zip.ZipInputStream

class AndroidTtsEngine(
    private val settingsRepository: SettingsRepository,
    private val voiceRepository: VoiceRepository
) : TtsEngine {

    private var tts: OfflineTts? = null
    private var loadedVoiceId: VoiceInfoId? = null
    private val initMutex = Mutex()

    private val _isInitializing = MutableStateFlow(false)
    override val isInitializing: StateFlow<Boolean> = _isInitializing.asStateFlow()

    override val isInitialized: Boolean
        get() = tts != null

    override suspend fun initialize(): Unit = withContext(Dispatchers.IO) {
        initMutex.withLock {
            val voiceInSettings = settingsRepository.getVoice().first()
            if (tts != null && loadedVoiceId == voiceInSettings.id) {
                return@withContext
            }

            _isInitializing.value = true
            try {
                tts = null
                loadedVoiceId = null

                var currentVoice = voiceRepository.observeVoice(voiceInSettings.id).first()
                    ?: error("Voice not found in repository")

                if (!currentVoice.downloadFinished() || currentVoice.modelFilePath.isBlank()) {
                    voiceRepository.downloadVoice(voiceInSettings)
                }

                currentVoice = voiceRepository.observeVoice(voiceInSettings.id)
                    .first { it != null && it.downloadFinished() }
                    ?: error("Failed to download voice '${voiceInSettings.name}'")

                val modelFile = File(currentVoice.modelFilePath)
                if (!modelFile.isFile || modelFile.length() == 0L) {
                    error("Downloaded voice model file missing or empty on disk for '${voiceInSettings.name}' at ${currentVoice.modelFilePath}")
                }

                val parentDir = modelFile.parentFile
                if (parentDir != null) {
                    OnnxMetadataInjector.processPiperModelDir(
                        PlatformFile(parentDir.absolutePath)
                    )
                }

                val baseFilesDir = File(FileKit.filesDir.absolutePath())
                val espeakDataDir = File(baseFilesDir, "espeak-ng-data")

                if (!File(espeakDataDir, "phontab").exists()) {
                    val zipBytes = Res.readBytes("files/espeak-ng-data.zip")
                    extractZipToDirectory(zipBytes, baseFilesDir)
                }

                val configFile = File(currentVoice.configFilePath)
                val tokensFile = File(modelFile.parentFile, "tokens.txt")

                if (configFile.exists()) {
                    val tokensText = parsePhonemeMapToTokens(configFile.readText())
                    if (tokensText.isNotBlank()) {
                        tokensFile.writeText(tokensText)
                    }
                }

                val tokensPath = if (tokensFile.exists() && tokensFile.length() > 0L) {
                    tokensFile.absolutePath
                } else {
                    currentVoice.configFilePath
                }

                val config = OfflineTtsConfig().apply {
                    model.vits.model = currentVoice.modelFilePath
                    model.vits.tokens = tokensPath
                    model.vits.dataDir = espeakDataDir.absolutePath

                    model.vits.noiseScale = 0.5f
                    model.vits.noiseScaleW = 0.55f
                    model.vits.lengthScale = 1.06f

                    model.numThreads = (Runtime.getRuntime().availableProcessors() / 2).coerceIn(2, 6)
                    model.provider = "cpu"
                    model.debug = false

                    maxNumSentences = 1
                    silenceScale = 0.3f
                }

                tts = OfflineTts(null, config)
                loadedVoiceId = voiceInSettings.id
            } finally {
                _isInitializing.value = false
            }
        }
    }

    override suspend fun synthesize(
        text: String
    ): Pair<ByteArray, Int> = withContext(Dispatchers.IO) {
        val voiceInSettings = settingsRepository.getVoice().first()
        if (!isInitialized || loadedVoiceId != voiceInSettings.id) {
            initialize()
        }

        val speed = settingsRepository.getSpeed().first()
        val engine = tts ?: error("Sherpa-Onnx OfflineTts engine not initialized.")
        val audio = engine.generate(text, sid = 0, speed = speed)

        val samples = audio.samples
        val pcmBytes = ByteArray(samples.size * 2)

        for (i in samples.indices) {
            val sampleShort = (samples[i].coerceIn(-1.0f, 1.0f) * 32767.0f).toInt().toShort()
            pcmBytes[i * 2] = (sampleShort.toInt() and 0xFF).toByte()
            pcmBytes[i * 2 + 1] = ((sampleShort.toInt() shr 8) and 0xFF).toByte()
        }

        Pair(pcmBytes, audio.sampleRate)
    }

    override suspend fun stop(): Unit = withContext(Dispatchers.IO) {
        initMutex.withLock {
            tts?.release()
            tts = null
            loadedVoiceId = null
        }
    }

    private fun parsePhonemeMapToTokens(configJsonText: String): String {
        return try {
            val json = Json { ignoreUnknownKeys = true }
            val root = json.parseToJsonElement(configJsonText).jsonObject
            val map = root["phoneme_id_map"]?.jsonObject ?: return ""

            val lines = mutableListOf<String>()
            val seenTokens = mutableSetOf<String>()

            for ((symbol, idElement) in map) {
                val id = when (idElement) {
                    is JsonArray -> idElement.firstOrNull()?.jsonPrimitive?.contentOrNull
                    else -> idElement.jsonPrimitive.contentOrNull
                } ?: continue

                if (symbol == " ") {
                    if (seenTokens.add(" ")) {
                        lines.add("  $id")
                    }
                } else {
                    var offset = 0
                    while (offset < symbol.length) {
                        val codePoint = symbol.codePointAt(offset)
                        val charStr = String(Character.toChars(codePoint))
                        offset += Character.charCount(codePoint)

                        if (seenTokens.add(charStr)) {
                            lines.add("$charStr $id")
                        }
                    }
                }
            }
            lines.joinToString("\n")
        } catch (_: Exception) {
            ""
        }
    }

    private fun extractZipToDirectory(zipBytes: ByteArray, targetParentDir: File) {
        targetParentDir.mkdirs()
        ZipInputStream(zipBytes.inputStream()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val file = File(targetParentDir, entry.name)
                if (entry.isDirectory) {
                    file.mkdirs()
                } else {
                    file.parentFile?.mkdirs()
                    file.outputStream().use { output ->
                        zip.copyTo(output)
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
    }
}
