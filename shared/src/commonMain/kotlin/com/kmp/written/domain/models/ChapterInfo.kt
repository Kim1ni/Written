package com.kmp.written.domain.models

import ai.koog.agents.core.tools.annotations.LLMDescription
import androidx.compose.runtime.Immutable
import com.kmp.written.data.database.entities.ChapterWithProgress
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

@Immutable
@Serializable
@SerialName("ChapterInfo")
@LLMDescription("Chapter information for chapter belonging to a book")
data class ChapterInfo(
    @property:LLMDescription("Unique identifier for the chapter")
    val id: ChapterInfoId,
    @property:LLMDescription("Unique identifier for the book the chapter belongs to")
    val bookInfoId: BookInfoId,
    @property:LLMDescription("The start page of the chapter")
    val sourceStartPage: Int,
    @property:LLMDescription("The end page of the chapter")
    val sourceEndPage: Int,
    @property:LLMDescription("The depth of the chapter in terms of nesting(e.g., series, part, chapter or level)")
    val depth: Int,
    @property:LLMDescription("The index(position) of the chapter in the book")
    val index: Int, // Position in book
    @property:LLMDescription("The title of the chapter")
    val title: String,
    @property:LLMDescription("The summary of the chapter")
    val summary: String,
    @property:LLMDescription("The complete content text of the chapter")
    val content: String,
    @property:LLMDescription("The sentence index of the last played sentence in the chapter")
    val lastPlayedSentenceIndex: Int,
    @property:LLMDescription("The played duration of the chapter")
    val playedDuration: Duration,
    @property:LLMDescription("The total duration of the chapter")
    val totalDuration: Duration,
    @property:LLMDescription("Whether the chapter is bookmarked or not")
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