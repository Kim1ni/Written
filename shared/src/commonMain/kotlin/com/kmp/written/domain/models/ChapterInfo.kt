package com.kmp.written.domain.models

import ai.koog.agents.core.tools.annotations.LLMDescription
import androidx.compose.runtime.Immutable
import com.kmp.written.data.database.entities.ChapterWithProgress
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

@Immutable
data class ChapterInfo(
    val id: ChapterInfoId,
    val bookInfoId: BookInfoId,
    val sourceStartPage: Int,
    val sourceEndPage: Int,
    val depth: Int,
    val index: Int, // Position in book
    val title: String,
    val summary: String,
    val content: String,
    val lastPlayedSentenceIndex: Int,
    val playedDuration: Duration,
    val totalDuration: Duration,
    val isBookmarked: Boolean,
) {
    val remainingDuration: Duration
        get() = totalDuration - playedDuration

    val formattedRemainingDurationText: String
        get() = when {
            readFinished() -> "Finished"
            readStarted() -> "${remainingDuration.formatRelative()} left"
            else -> totalDuration.formatRelative()
        }

    val progress: Float
        get() = if (totalDuration > Duration.ZERO) {
            (playedDuration / totalDuration).toFloat().coerceIn(0f, 1f)
        } else 0f

    fun readStarted(): Boolean = playedDuration > 0.seconds
    fun readFinished(): Boolean = playedDuration == totalDuration && playedDuration > 0.seconds
}

fun Duration.formatRelative(): String {
    val hours = this.inWholeHours
    val minutes = this.inWholeMinutes
    val seconds = this.inWholeSeconds

    return when {
        hours > 0 -> "$hours hour${if (hours > 1) "s" else ""}"
        minutes > 0 -> "$minutes minute${if (minutes > 1) "s" else ""}"
        else -> "$seconds second${if (seconds > 1) "s" else ""}"
    }
}

fun ChapterWithProgress.toChapterInfo(): ChapterInfo = ChapterInfo(
    id = chapter.id,
    bookInfoId = chapter.bookInfoId,
    sourceStartPage = chapter.sourceStartPage,
    sourceEndPage = chapter.sourceEndPage,
    depth = chapter.depth,
    index = chapter.index,
    title = chapter.title,
    content = "",// Lazily loaded later on during playback
    summary = chapter.summary,
    lastPlayedSentenceIndex = progress?.lastPlayedSentenceIndex ?: 0,
    playedDuration = progress?.playedDuration ?: Duration.ZERO,
    totalDuration = progress?.totalDuration ?: chapter.duration,
    isBookmarked = chapter.isBookmarked
)