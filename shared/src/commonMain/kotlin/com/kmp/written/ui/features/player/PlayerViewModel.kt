package com.kmp.written.ui.features.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kmp.written.domain.models.BookInfo
import com.kmp.written.domain.models.ChapterInfo
import com.kmp.written.domain.models.ChapterInfoId
import com.kmp.written.domain.models.VoiceInfo
import com.kmp.written.domain.player.ChapterPlayer
import com.kmp.written.domain.player.models.ChapterPlayerState
import com.kmp.written.domain.player.models.PlayerChapter
import com.kmp.written.domain.repositories.BookRepository
import com.kmp.written.domain.repositories.ChapterRepository
import com.kmp.written.domain.repositories.VoiceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

data class PlayerUiState(
    val chapter: ChapterInfo? = null,
    val playerState: ChapterPlayerState = ChapterPlayerState(),
    val voices: List<VoiceInfo> = emptyList()
) {
    val playingChapter: PlayerChapter? get() = playerState.currentChapter
    val isPlaying: Boolean get() = playerState.isPlaying
    val isSeeking: Boolean get() = playerState.isSeeking
    val progressFraction: Float
        get() = if (playerState.totalDuration > Duration.ZERO) {
            (playerState.timeElapsed / playerState.totalDuration).toFloat().coerceIn(0f, 1f)
        } else 0f
    val timeElapsed: Duration get() = playerState.timeElapsed
    val totalDuration: Duration get() = playerState.totalDuration
    val selectedVoice: VoiceInfo? get() = playerState.playbackVoice
    val currentChapterIndex: Int get() = playerState.currentChapterIndex
    val totalChaptersCount: Int get() = playerState.totalChaptersInBook
    val queue: List<PlayerChapter> get() = playerState.queue
}

class PlayerViewModel(
    val chapterPlayer: ChapterPlayer,
    private val chapterRepository: ChapterRepository,
    private val voiceRepository: VoiceRepository
) : ViewModel() {

    val playerState: StateFlow<ChapterPlayerState> = chapterPlayer.playerState

    private val activeChapter = MutableStateFlow<ChapterInfo?>(null)

    val voices: StateFlow<List<VoiceInfo>> = voiceRepository.observeVoices()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val uiState: StateFlow<PlayerUiState> = combine(
        playerState,
        voices,
        activeChapter
    ) { pState, vList, c ->
        PlayerUiState(
            chapter = c,
            playerState = pState,
            voices = vList
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PlayerUiState()
    )

    fun onPlay() {
        chapterPlayer.play()
    }

    fun onPause() {
        chapterPlayer.pause()
    }

    fun togglePlayPause() {
        if (playerState.value.isPlaying) {
            onPause()
        } else {
            onPlay()
        }
    }

    fun onAdvanceBy(duration: Duration) {
        chapterPlayer.advanceBy(duration)
    }

    fun onRewindBy(duration: Duration) {
        chapterPlayer.rewindBy(duration)
    }

    fun rewind10s() {
        onRewindBy(10.seconds)
    }

    fun onSeekingStarted() {
        chapterPlayer.onSeekingStarted()
    }

    fun onSeekingFinished(newElapsed: Duration) {
        chapterPlayer.onSeekingFinished(newElapsed)
    }

    fun onNext() {
        chapterPlayer.next()
    }

    fun onPrevious() {
        chapterPlayer.previous()
    }

    fun seekToSentence(sentenceIndex: Int) {
        chapterPlayer.onSeekingFinished(sentenceIndex)
    }

    fun seekToChapter(chapter: PlayerChapter) {
        chapterPlayer.seekToChapter(chapter)
    }

    fun swapQueueItems(fromPosition: Int, toPosition: Int) {
        chapterPlayer.swapQueueItems(fromPosition, toPosition)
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