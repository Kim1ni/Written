package com.kmp.written.ui.features.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kmp.written.domain.models.BookInfo
import com.kmp.written.domain.models.ChapterInfo
import com.kmp.written.domain.models.ChapterInfoId
import com.kmp.written.domain.models.VoiceInfo
import com.kmp.written.domain.models.VoiceInfoId
import com.kmp.written.domain.player.ChapterPlayer
import com.kmp.written.domain.player.models.ChapterPlayerState
import com.kmp.written.domain.player.models.PlayerChapter
import com.kmp.written.domain.repositories.BookRepository
import com.kmp.written.domain.repositories.ChapterRepository
import com.kmp.written.domain.repositories.VoiceRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class PlayerViewModel(
    val chapterPlayer: ChapterPlayer,
    private val bookRepository: BookRepository,
    private val chapterRepository: ChapterRepository,
    private val voiceRepository: VoiceRepository
) : ViewModel() {

    val playerState: StateFlow<ChapterPlayerState> = chapterPlayer.playerState

    val voices: StateFlow<List<VoiceInfo>> = voiceRepository.observeVoices()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun playChapter(book: BookInfo, chapter: ChapterInfo) {
        val playerChapter = PlayerChapter(book, chapter)
        chapterPlayer.play(playerChapter)
    }

    fun playBook(book: BookInfo, chapters: List<ChapterInfo>) {
        val playerChapters = chapters.map { PlayerChapter(book, it) }
        if (playerChapters.isNotEmpty()) {
            chapterPlayer.play(playerChapters)
        }
    }

    fun togglePlayPause() {
        if (playerState.value.isPlaying) {
            chapterPlayer.pause()
        } else {
            chapterPlayer.play()
        }
    }

    fun rewind10s() {
        chapterPlayer.rewindBy(10.seconds)
    }

    fun forward10s() {
        chapterPlayer.advanceBy(10.seconds)
    }

    fun nextChapter() {
        chapterPlayer.next()
    }

    fun previousChapter() {
        chapterPlayer.previous()
    }

    fun seekToFraction(fraction: Float) {
        val total = playerState.value.totalDuration
        if (total > Duration.ZERO) {
            val targetMs = (total.inWholeMilliseconds * fraction.coerceIn(0f, 1f)).toLong()
            chapterPlayer.onSeekingFinished(targetMs.milliseconds)
        }
    }

    fun seekToSentence(sentenceIndex: Int) {
        chapterPlayer.seekToSentence(sentenceIndex)
    }

    fun toggleSpeed() {
        val speeds = listOf(1.0f, 1.25f, 1.5f, 2.0f, 0.75f)
        val currentSpeed = playerState.value.playbackSpeed
        val nextIdx = (speeds.indexOfFirst { kotlin.math.abs(it - currentSpeed) < 0.05f } + 1) % speeds.size
        chapterPlayer.setSpeed(speeds[nextIdx])
    }

    fun toggleBookmark(chapterId: ChapterInfoId) {
        viewModelScope.launch {
            chapterRepository.toggleChapterBookmarked(chapterId)
        }
    }

    fun selectVoice(voice: VoiceInfo) {
        chapterPlayer.setVoice(voice)
    }

    fun downloadVoice(voice: VoiceInfo) {
        viewModelScope.launch {
            voiceRepository.downloadVoice(voice)
        }
    }

    fun cancelVoiceDownload(voice: VoiceInfo) {
        viewModelScope.launch {
            voiceRepository.cancelVoiceDownload(voice)
        }
    }
}
