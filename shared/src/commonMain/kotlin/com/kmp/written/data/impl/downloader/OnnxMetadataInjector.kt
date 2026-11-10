package com.kmp.written.data.impl.downloader

import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.absolutePath
import io.github.vinceglb.filekit.exists
import io.github.vinceglb.filekit.readString
import io.github.vinceglb.filekit.resolve
import io.github.vinceglb.filekit.source
import io.github.vinceglb.filekit.write
import kotlinx.io.buffered
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import kotlin.collections.iterator

object OnnxMetadataInjector {

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Processes a downloaded Piper model directory:
     * 1. Generates `tokens.txt` from `config.json`'s `phoneme_id_map`.
     * 2. Injects missing ONNX metadata (`sample_rate`, `comment=piper`, `has_espeak=1`, etc.) directly into `model.onnx`.
     */
    suspend fun processPiperModelDir(modelDir: PlatformFile) {
        val onnxFile = modelDir.resolve("model.onnx")
        val configFile = modelDir.resolve("config.json")
        val tokensFile = modelDir.resolve("tokens.txt")

        if (!onnxFile.exists() || !configFile.exists()) return

        val configText = configFile.readString()

        // 1. Generate tokens.txt if missing
        if (!tokensFile.exists()) {
            val tokensText = generateTokensTxt(configText)
            if (tokensText.isNotBlank()) {
                tokensFile.write(tokensText.encodeToByteArray())
            }
        }

        // 2. Embed ONNX metadata if 'sample_rate' is missing
        if (!hasSampleRate(onnxFile)) {
            val metadata = parseMetadata(configText)
            val metadataEntries = mapOf(
                "model_type" to metadata.modelType,
                "comment" to metadata.comment,
                "language" to metadata.language,
                "voice" to metadata.voice,
                "has_espeak" to metadata.hasEspeak,
                "n_speakers" to metadata.nSpeakers,
                "sample_rate" to metadata.sampleRate
            )

            val extraBytes = mutableListOf<Byte>()
            for ((key, value) in metadataEntries) {
                extraBytes.addAll(encodeMetadataEntry(key, value).toList())
            }

            File(onnxFile.absolutePath()).appendBytes(extraBytes.toByteArray())
        }
    }

    private fun hasSampleRate(onnxFile: PlatformFile): Boolean {
        val needle = "sample_rate".encodeToByteArray()
        val buffer = ByteArray(65536)
        var overlapSize = 0

        return onnxFile.source().buffered().use { source ->
            while (true) {
                val read = source.readAtMostTo(buffer, overlapSize, buffer.size - overlapSize)
                if (read <= 0) break
                val totalBytes = overlapSize + read

                for (i in 0..(totalBytes - needle.size)) {
                    var match = true
                    for (j in needle.indices) {
                        if (buffer[i + j] != needle[j]) {
                            match = false
                            break
                        }
                    }
                    if (match) return true
                }

                overlapSize = (needle.size - 1).coerceAtMost(totalBytes)
                buffer.copyInto(buffer, 0, totalBytes - overlapSize, totalBytes)
            }
            false
        }
    }

    private fun encodeMetadataEntry(key: String, value: String): ByteArray {
        val keyBytes = key.encodeToByteArray()
        val valueBytes = value.encodeToByteArray()

        val keyEntry = byteArrayOf(0x0A) + encodeVarint(keyBytes.size) + keyBytes
        val valueEntry = byteArrayOf(0x12) + encodeVarint(valueBytes.size) + valueBytes
        val entryPayload = keyEntry + valueEntry

        return byteArrayOf(0x72) + encodeVarint(entryPayload.size) + entryPayload
    }

    private fun encodeVarint(value: Int): ByteArray {
        var v = value
        val bytes = mutableListOf<Byte>()
        while (v >= 0x80) {
            bytes.add(((v and 0x7F) or 0x80).toByte())
            v = v ushr 7
        }
        bytes.add((v and 0x7F).toByte())
        return bytes.toByteArray()
    }

    private data class MetadataInfo(
        val modelType: String = "vits",
        val comment: String = "piper",
        val language: String = "en",
        val voice: String = "en-us",
        val hasEspeak: String = "1",
        val nSpeakers: String = "1",
        val sampleRate: String = "22050"
    )

    private fun parseMetadata(jsonText: String): MetadataInfo {
        return try {
            val root = json.parseToJsonElement(jsonText).jsonObject
            val lang = root["language"]?.jsonObject?.get("code")?.jsonPrimitive?.content ?: "en"
            val voice = root["espeak"]?.jsonObject?.get("voice")?.jsonPrimitive?.content ?: "en-us"
            val nSpeakers = root["num_speakers"]?.jsonPrimitive?.content ?: "1"
            val sampleRate = root["audio"]?.jsonObject?.get("sample_rate")?.jsonPrimitive?.content ?: "22050"

            MetadataInfo(
                language = lang,
                voice = voice,
                nSpeakers = nSpeakers,
                sampleRate = sampleRate
            )
        } catch (_: Exception) {
            MetadataInfo()
        }
    }

    private fun generateTokensTxt(jsonText: String): String {
        return try {
            val root = json.parseToJsonElement(jsonText).jsonObject
            val map = root["phoneme_id_map"]?.jsonObject ?: return ""
            val lines = mutableListOf<String>()
            val seenTokens = mutableSetOf<String>()

            for ((symbol, elem) in map) {
                val id = if (elem is JsonArray) {
                    elem.firstOrNull()?.jsonPrimitive?.content
                } else {
                    elem.jsonPrimitive.content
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
}
