package com.kmp.written.domain.player.models

import com.kmp.written.domain.models.VoiceInfo
import kotlin.time.Duration

data class ChapterPlayerState(
    val currentChapter: PlayerChapter? = null,
    val queue: List<PlayerChapter> = emptyList(),
    val isPlaying: Boolean = false,
    val isSeeking: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val playbackVoice: VoiceInfo? = null,
    val timeElapsed: Duration = Duration.ZERO,
    val totalDuration: Duration = Duration.ZERO,
    val sentences: List<String> = emptyList(),
    val currentSentenceIndex: Int = 0,
    val currentChapterIndex: Int = 0,
    val totalChaptersInBook: Int = 1,
) {
    val isChapterCompleted: Boolean
        get() = totalDuration > Duration.ZERO && (timeElapsed >= totalDuration || (sentences.isNotEmpty() && currentSentenceIndex >= sentences.lastIndex))
}