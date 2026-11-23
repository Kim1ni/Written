package com.kmp.written.domain.player.tts.models

import com.kmp.written.domain.models.VoiceInfo
import com.kmp.written.domain.models.VoiceInfoId

/**
 * Catalogue object containing recommended Piper TTS voice models.
 */
object DefaultVoices {
    private fun createVoiceInfo(
        id: String,
        voiceName: String,
        speaker: String,
        languageCode: String,
        country: String,
        quality: String,
        description: String,
    ): VoiceInfo {
        val lang = "${languageCode}_$country"
        val baseUrl = "https://huggingface.co/rhasspy/piper-voices/resolve/main/$languageCode/$lang/$speaker/$quality"
        val modelUrl = "$baseUrl/$id.onnx"
        val configUrl = "$modelUrl.json"

        return VoiceInfo(
            id = VoiceInfoId(id),
            name = voiceName,
            description = description,
            modelUrl = modelUrl,
            configUrl = configUrl,
            modelFilePath = "",
            configFilePath = "",
            downloadedBytes = 0L,
            totalDownloadableBytes = 0L
        )
    }

    // --- English (US) ---

    val LESSAC_MEDIUM = createVoiceInfo(
        id = "en_US-lessac-medium",
        voiceName = "Lessac (Medium)",
        speaker = "lessac",
        languageCode = "en",
        country = "US",
        quality = "medium",
        description = "Articulate and measured American female voice, reducing cognitive load during technical or non-fiction reading.",
    )

    val LJ_SPEECH_HIGH = createVoiceInfo(
        id = "en_US-ljspeech-high",
        voiceName = "LJ Speech (High)",
        speaker = "ljspeech",
        languageCode = "en",
        country = "US",
        quality = "high",
        description = "Clear, resonant American female voice well-suited for classic literature and long storytelling sessions.",
    )

    val LJ_SPEECH_MEDIUM = createVoiceInfo(
        id = "en_US-ljspeech-medium",
        voiceName = "LJ Speech (Medium)",
        speaker = "ljspeech",
        languageCode = "en",
        country = "US",
        quality = "medium",
        description = "Balanced American female narrator, great for daily reading.",
    )

    val RYAN_HIGH = createVoiceInfo(
        id = "en_US-ryan-high",
        voiceName = "Ryan (High)",
        speaker = "ryan",
        languageCode = "en",
        country = "US",
        quality = "high",
        description = "Deep, warm American male narrator offering natural prosody for fiction and commercial reading.",
    )

    val RYAN_MEDIUM = createVoiceInfo(
        id = "en_US-ryan-medium",
        voiceName = "Ryan (Medium)",
        speaker = "ryan",
        languageCode = "en",
        country = "US",
        quality = "medium",
        description = "Lightweight version of Ryan, warm American male voice.",
    )

    val AMY_MEDIUM = createVoiceInfo(
        id = "en_US-amy-medium",
        voiceName = "Amy (Medium)",
        speaker = "amy",
        languageCode = "en",
        country = "US",
        quality = "medium",
        description = "Expressive and friendly American female voice.",
    )

    val KRISTIN_MEDIUM = createVoiceInfo(
        id = "en_US-kristin-medium",
        voiceName = "Kristin (Medium)",
        speaker = "kristin",
        languageCode = "en",
        country = "US",
        quality = "medium",
        description = "Balanced, conversational American female voice trained on extended multi-hour book readings.",
    )

    val BRYCE_MEDIUM = createVoiceInfo(
        id = "en_US-bryce-medium",
        voiceName = "Bryce (Medium)",
        speaker = "bryce",
        languageCode = "en",
        country = "US",
        quality = "medium",
        description = "Friendly, energetic American male voice.",
    )

    val JOE_MEDIUM = createVoiceInfo(
        id = "en_US-joe-medium",
        voiceName = "Joe (Medium)",
        speaker = "joe",
        languageCode = "en",
        country = "US",
        quality = "medium",
        description = "Clear, steady American male voice.",
    )

    val JOHN_MEDIUM = createVoiceInfo(
        id = "en_US-john-medium",
        voiceName = "John (Medium)",
        speaker = "john",
        languageCode = "en",
        country = "US",
        quality = "medium",
        description = "Crisp, professional American male voice.",
    )

    val KATELYN_MEDIUM = createVoiceInfo(
        id = "en_US-katelyn-medium",
        voiceName = "Katelyn (Medium)",
        speaker = "katelyn",
        languageCode = "en",
        country = "US",
        quality = "medium",
        description = "Warm and articulate American female narrator.",
    )

    val DANNY_LOW = createVoiceInfo(
        id = "en_US-danny-low",
        voiceName = "Danny (Low)",
        speaker = "danny",
        languageCode = "en",
        country = "US",
        quality = "low",
        description = "Ultra-fast, lightweight American male voice for fast reading.",
    )

    // --- English (UK / GB) ---

    val CORI_HIGH = createVoiceInfo(
        id = "en_GB-cori-high",
        voiceName = "Cori (High)",
        speaker = "cori",
        languageCode = "en",
        country = "GB",
        quality = "high",
        description = "Gentle British female delivery with high acoustic clarity, effective for fantasy and historical narratives.",
    )

    val CORI_MEDIUM = createVoiceInfo(
        id = "en_GB-cori-medium",
        voiceName = "Cori (Medium)",
        speaker = "cori",
        languageCode = "en",
        country = "GB",
        quality = "medium",
        description = "Clear British female voice with balanced tone.",
    )

    val ALAN_MEDIUM = createVoiceInfo(
        id = "en_GB-alan-medium",
        voiceName = "Alan (Medium)",
        speaker = "alan",
        languageCode = "en",
        country = "GB",
        quality = "medium",
        description = "Refined British male voice, excelente for fiction and classical works.",
    )

    val SEMAINE_MEDIUM = createVoiceInfo(
        id = "en_GB-semaine-medium",
        voiceName = "Semaine (Medium)",
        speaker = "semaine",
        languageCode = "en",
        country = "GB",
        quality = "medium",
        description = "Expressive British female conversational voice.",
    )

    val SOUTHERN_ENGLISH_FEMALE_LOW = createVoiceInfo(
        id = "en_GB-southern_english_female-low",
        voiceName = "Southern Female (Low)",
        speaker = "southern_english_female",
        languageCode = "en",
        country = "GB",
        quality = "low",
        description = "Lightweight Southern British female voice.",
    )

    // --- German ---

    val THORSTEN_HIGH = createVoiceInfo(
        id = "de_DE-thorsten-high",
        voiceName = "Thorsten (High)",
        speaker = "thorsten",
        languageCode = "de",
        country = "DE",
        quality = "high",
        description = "Deep, resonant German male narrator.",
    )

    val THORSTEN_MEDIUM = createVoiceInfo(
        id = "de_DE-thorsten-medium",
        voiceName = "Thorsten (Medium)",
        speaker = "thorsten",
        languageCode = "de",
        country = "DE",
        quality = "medium",
        description = "Clear German male voice.",
    )

    // --- French ---

    val UPMC_MEDIUM = createVoiceInfo(
        id = "fr_FR-upmc-medium",
        voiceName = "UpMC (Medium)",
        speaker = "upmc",
        languageCode = "fr",
        country = "FR",
        quality = "medium",
        description = "Smooth, natural French female voice.",
    )

    // --- Spanish ---

    val DAVEN_MEDIUM = createVoiceInfo(
        id = "es_ES-daven-medium",
        voiceName = "Daven (Medium)",
        speaker = "daven",
        languageCode = "es",
        country = "ES",
        quality = "medium",
        description = "Clear and articulate Spanish male narrator.",
    )

    val SHARVARD_MEDIUM = createVoiceInfo(
        id = "es_ES-sharvard-medium",
        voiceName = "Sharvard (Medium)",
        speaker = "sharvard",
        languageCode = "es",
        country = "ES",
        quality = "medium",
        description = "Expressive Spanish female narrator.",
    )

    val voices: List<VoiceInfo> = listOf(
        LESSAC_MEDIUM,
        LJ_SPEECH_HIGH,
        LJ_SPEECH_MEDIUM,
        RYAN_HIGH,
        RYAN_MEDIUM,
        AMY_MEDIUM,
        KRISTIN_MEDIUM,
        BRYCE_MEDIUM,
        JOE_MEDIUM,
        JOHN_MEDIUM,
        KATELYN_MEDIUM,
        DANNY_LOW,
        CORI_HIGH,
        CORI_MEDIUM,
        ALAN_MEDIUM,
        SEMAINE_MEDIUM,
        SOUTHERN_ENGLISH_FEMALE_LOW,
        THORSTEN_HIGH,
        THORSTEN_MEDIUM,
        UPMC_MEDIUM,
        DAVEN_MEDIUM,
        SHARVARD_MEDIUM,
    )

    fun fromId(id: String): VoiceInfo? = voices.find { it.id.value.equals(id, ignoreCase = true) }
}
