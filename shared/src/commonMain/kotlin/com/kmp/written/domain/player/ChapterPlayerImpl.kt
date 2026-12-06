package com.kmp.written.domain.player

import co.touchlab.kermit.Logger
import com.kmp.written.domain.models.ChapterInfoId
import com.kmp.written.domain.models.VoiceInfo
import com.kmp.written.domain.player.models.ChapterPlayerState
import com.kmp.written.domain.player.models.PlayerChapter
import com.kmp.written.domain.player.models.toPlayerChapter
import com.kmp.written.domain.player.pipeline.TtsAudioPipeline
import com.kmp.written.domain.repositories.BookRepository
import com.kmp.written.domain.repositories.ChapterRepository
import com.kmp.written.domain.repositories.QueueRepository
import com.kmp.written.domain.repositories.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Extension function allowing combine to accept 8 Flows.
 */
private fun <T1, T2, T3, T4, T5, T6, T7, T8, R> combine(
    flow1: Flow<T1>,
    flow2: Flow<T2>,
    flow3: Flow<T3>,
    flow4: Flow<T4>,
    flow5: Flow<T5>,
    flow6: Flow<T6>,
    flow7: Flow<T7>,
    flow8: Flow<T8>,
    transform: suspend (T1, T2, T3, T4, T5, T6, T7, T8) -> R
): Flow<R> = combine(flow1, flow2, flow3, flow4, flow5, flow6, flow7, flow8) { args ->
    @Suppress("UNCHECKED_CAST")
    transform(
        args[0] as T1,
        args[1] as T2,
        args[2] as T3,
        args[3] as T4,
        args[4] as T5,
        args[5] as T6,
        args[6] as T7,
        args[7] as T8
    )
}

class ChapterPlayerImpl(
    private val audioTts: TtsAudioPipeline,
    private val chapterRepository: ChapterRepository,
    private val bookRepository: BookRepository,
    private val settingsRepository: SettingsRepository,
    private val queueRepository: QueueRepository,
) : ChapterPlayer {

    private val logger = Logger.withTag("ChapterPlayerImpl")
    private val coroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _playerState = MutableStateFlow(ChapterPlayerState())
    private var lastPersistedMs = 0L

    init {
        coroutineScope.launch {
            // Grouped so the sentence flows are real inputs (not read via .value inside the
            // transform) while staying within the 8-flow combine above.
            val settings = combine(
                settingsRepository.getSpeed(),
                settingsRepository.getVoice()
            ) { speed, voice -> speed to voice }

            val sentenceInfo = combine(
                audioTts.sentencesList,
                audioTts.currentSentenceIndex
            ) { sentences, index -> sentences to index }

            combine(
                queueRepository.peek(),
                queueRepository.observeQueue(),
                audioTts.isPlaying,
                audioTts.isSeeking,
                audioTts.timeElapsed,
                audioTts.totalDuration,
                settings,
                sentenceInfo
            ) { currentChapter, queue, isPlaying, isSeeking, timeElapsed, totalDuration, settingsPair, sentencePair ->
                val [playbackSpeed, selectedVoice] = settingsPair
                val [sentences, sentenceIndex] = sentencePair

                val effectiveTimeElapsed = if (isPlaying || isSeeking || timeElapsed > Duration.ZERO) {
                    timeElapsed
                } else {
                    currentChapter?.playedDuration ?: Duration.ZERO
                }

                val effectiveTotalDuration = if (totalDuration > Duration.ZERO) {
                    totalDuration
                } else {
                    currentChapter?.duration ?: Duration.ZERO
                }

                val activeQueueIndex = if (currentChapter != null) {
                    queue.indexOfFirst { it.uid == currentChapter.uid }.takeIf { it != -1 } ?: currentChapter.index
                } else 0

                ChapterPlayerState(
                    currentChapter = currentChapter,
                    queue = queue,
                    isPlaying = isPlaying,
                    isSeeking = isSeeking,
                    playbackVoice = selectedVoice,
                    timeElapsed = effectiveTimeElapsed,
                    totalDuration = effectiveTotalDuration,
                    playbackSpeed = playbackSpeed,
                    sentences = sentences,
                    currentSentenceIndex = sentenceIndex,
                    currentChapterIndex = activeQueueIndex,
                    totalChaptersInBook = queue.size.coerceAtLeast(1)
                )
            }.catch { error ->
                logger.e(error) { "Error collecting player state inputs" }
                throw error
            }.collect { state ->
                _playerState.value = state
            }
        }
    }

    override val playerState: StateFlow<ChapterPlayerState> = _playerState.asStateFlow()

    private fun persistProgressThrottled(
        chapterId: ChapterInfoId,
        sentenceIndex: Int,
        positionMs: Long,
        totalMs: Long
    ) {
        if (abs(positionMs - lastPersistedMs) >= 1500L || positionMs == totalMs || positionMs == 0L) {
            lastPersistedMs = positionMs
            logger.d { "Persisting progress -> chapter: ${chapterId.value}, sentenceIdx: $sentenceIndex, pos: ${positionMs}ms / ${totalMs}ms" }
            coroutineScope.launch {
                chapterRepository.upsertChapterProgress(
                    chapterId = chapterId,
                    sentenceIndex = sentenceIndex,
                    positionMs = positionMs,
                    totalMs = totalMs
                )
            }
        }
    }

    /**
     * The single place that starts the pipeline for a chapter. Every entry point
     * (play, next, previous, seek) goes through here so progress persistence,
     * auto-advance and error handling stay identical.
     */
    private fun startChapter(
        chapter: PlayerChapter,
        positionMs: Long,
        keepPaused: Boolean = false,
        targetSentenceIndex: Int? = null,
    ) {
        coroutineScope.launch {
            bookRepository.updateBookLastPlayed(chapter.bookId, chapter.uid)
            val chapterText = chapterRepository.chapterText(chapter.uid)
            logger.i { "Starting '${chapter.title}' (${chapterText.length} chars) at ${positionMs}ms, targetSentenceIdx=$targetSentenceIndex, keepPaused=$keepPaused" }

            audioTts.playText(
                scope = coroutineScope,
                text = chapterText,
                positionMs = positionMs,
                keepPaused = keepPaused,
                targetSentenceIndex = targetSentenceIndex,
                onProgress = { sentenceIndex, pos, totalMs ->
                    persistProgressThrottled(chapter.uid, sentenceIndex, pos, totalMs)
                },
                onFinished = {
                    logger.i { "Playback finished for '${chapter.title}'." }
                },
                onError = { error ->
                    logger.e(error) { "Playback failed for '${chapter.title}'" }
                }
            )
        }
    }

    override fun addToQueue(chapter: PlayerChapter) {
        logger.i { "addToQueue -> chapter: '${chapter.title}'" }
        coroutineScope.launch {
            queueRepository.enqueue(chapter)
        }
    }

    override fun addToQueue(chapters: List<PlayerChapter>) {
        logger.i { "addToQueue -> ${chapters.size} chapters" }
        coroutineScope.launch {
            queueRepository.enqueue(chapters)
        }
    }

    override fun removeAllFromQueue() {
        logger.i { "removeAllFromQueue called" }
        coroutineScope.launch {
            queueRepository.dequeue()
        }
    }

    override fun play() {
        val currentState = _playerState.value
        logger.i { "play() called -> isPaused: ${audioTts.isPaused.value}, currentChapter: '${currentState.currentChapter?.title}'" }

        if (audioTts.isPaused.value) {
            logger.i { "Resuming audio pipeline" }
            audioTts.resume()
            return
        }

        val currentChapter = currentState.currentChapter ?: run {
            logger.w { "play() called but currentChapter is null" }
            return
        }

        val voice = currentState.playbackVoice ?: run {
            logger.w { "play() called but no voice is available" }
            return
        }

        logger.i { "Playing '${currentChapter.title}' with voice '${voice.name}' @ ${currentState.playbackSpeed}x" }
        startChapter(currentChapter, currentState.timeElapsed.inWholeMilliseconds)
    }

    override fun play(chapter: PlayerChapter) {
        logger.i { "play(chapter) called -> '${chapter.title}' (index: ${chapter.index})" }
        coroutineScope.launch {
            queueRepository.dequeue()

            val remainingChapterInfos = chapterRepository.chaptersFrom(
                bookId = chapter.bookId,
                fromIndex = chapter.index
            )

            val remainingPlayerChapters = remainingChapterInfos.map { chapterInfo ->
                chapterInfo.toPlayerChapter(chapter)
            }

            val savedSentenceIndex = remainingChapterInfos.firstOrNull()?.lastPlayedSentenceIndex

            logger.i { "Enqueuing ${remainingPlayerChapters.size} chapters starting from index ${chapter.index}, savedSentenceIdx=$savedSentenceIndex" }
            play(remainingPlayerChapters, initialSentenceIndex = savedSentenceIndex)
        }
    }

    override fun play(chapters: List<PlayerChapter>) {
        play(chapters, initialSentenceIndex = null)
    }

    private fun play(chapters: List<PlayerChapter>, initialSentenceIndex: Int? = null) {
        logger.i { "play(chapters, initialSentenceIdx=$initialSentenceIndex) called -> ${chapters.size} chapters" }
        if (chapters.isEmpty()) return

        coroutineScope.launch {
            queueRepository.enqueue(chapters)
            val firstChapter = chapters.first()
            val duration = firstChapter.duration
            val played = firstChapter.playedDuration
            val resumeMs = if (played > Duration.ZERO && (duration == null || played < duration)) {
                played.inWholeMilliseconds
            } else {
                0L
            }
            startChapter(
                chapter = firstChapter,
                positionMs = resumeMs,
                targetSentenceIndex = if (resumeMs > 0L) initialSentenceIndex else null
            )
        }
    }

    override fun pause() {
        logger.i { "pause() called" }
        audioTts.pause()
    }

    override fun stop() {
        logger.i { "stop() called" }
        audioTts.stop()
    }

    override fun next() {
        logger.i { "next() called" }
        coroutineScope.launch {
            val nextChapter = queueRepository.stepNext()
            if (nextChapter != null) {
                logger.i { "Stepped to next chapter in queue: '${nextChapter.title}'" }
                val duration = nextChapter.duration
                val played = nextChapter.playedDuration
                val resumeMs = if (played > Duration.ZERO && (duration == null || played < duration)) {
                    played.inWholeMilliseconds
                } else {
                    0L
                }
                startChapter(nextChapter, positionMs = resumeMs)
            } else {
                logger.i { "No next chapter in queue. Stopping playback." }
                stop()
            }
        }
    }

    override fun previous() {
        logger.i { "previous() called" }
        coroutineScope.launch {
            val currentState = _playerState.value

            if (currentState.timeElapsed > 3.seconds) {
                logger.i { "timeElapsed > 3s, rewinding to 0s in current chapter" }
                onSeekingFinished(Duration.ZERO)
            } else {
                val previousChapter = queueRepository.stepPrevious()
                if (previousChapter != null) {
                    logger.i { "Stepped to previous chapter in queue: '${previousChapter.title}'" }
                    startChapter(previousChapter, positionMs = 0L)
                } else {
                    logger.i { "No previous chapter. Rewinding current chapter to 0s." }
                    onSeekingFinished(Duration.ZERO)
                }
            }
        }
    }

    override fun advanceBy(duration: Duration) {
        val state = _playerState.value
        val currentMs = state.timeElapsed.inWholeMilliseconds
        val targetMs = (currentMs + duration.inWholeMilliseconds)
            .coerceAtMost(state.totalDuration.inWholeMilliseconds)
        logger.i { "advanceBy($duration) -> current: ${currentMs}ms, target: ${targetMs}ms" }
        onSeekingFinished(targetMs.milliseconds)
    }

    override fun rewindBy(duration: Duration) {
        val currentMs = _playerState.value.timeElapsed.inWholeMilliseconds
        val targetMs = (currentMs - duration.inWholeMilliseconds).coerceAtLeast(0L)
        logger.i { "rewindBy($duration) -> current: ${currentMs}ms, target: ${targetMs}ms" }
        onSeekingFinished(targetMs.milliseconds)
    }

    override fun onSeekingStarted() {
        logger.i { "onSeekingStarted() called" }
        audioTts.onSeekingStarted()
    }

    override fun onSeekingFinished(duration: Duration) {
        logger.i { "onSeekingFinished(duration: $duration) called" }
        val currentChapter = _playerState.value.currentChapter ?: run {
            logger.w { "onSeekingFinished called but currentChapter is null" }
            // Nothing to restart, so playText() won't clear the flag. Do it here.
            audioTts.onSeekingFinished()
            return
        }

        // NOTE: we do NOT call audioTts.onSeekingFinished() here. playText() clears the flag
        // itself right after raising its buffering flag, so isSeeking stays true through the
        // chapter text load instead of flickering false.
        startChapter(
            chapter = currentChapter,
            positionMs = duration.inWholeMilliseconds,
            // Seeking while paused stays paused. Remove this line to make seeks resume playback.
            keepPaused = audioTts.isPaused.value,
        )
    }

    override fun onSeekingFinished(sentenceIndex: Int) {
        logger.i { "onSeekingFinished(sentenceIndex: $sentenceIndex) called" }
        val currentChapter = _playerState.value.currentChapter ?: run {
            logger.w { "onSeekingFinished called but currentChapter is null" }
            audioTts.onSeekingFinished()
            return
        }

        val startMs = audioTts.getSentenceStartMs(sentenceIndex)
        startChapter(
            chapter = currentChapter,
            positionMs = startMs,
            keepPaused = audioTts.isPaused.value,
            targetSentenceIndex = sentenceIndex
        )
    }

    override fun seekToChapter(chapter: PlayerChapter) {
        logger.i { "seekToChapter -> '${chapter.title}'" }
        coroutineScope.launch {
            queueRepository.selectQueueItem(chapter)
            val duration = chapter.duration
            val played = chapter.playedDuration
            val resumeMs = if (played > Duration.ZERO && (duration == null || played < duration)) {
                played.inWholeMilliseconds
            } else {
                0L
            }
            startChapter(chapter, positionMs = resumeMs)
        }
    }

    override fun swapQueueItems(fromPosition: Int, toPosition: Int) {
        logger.i { "swapQueueItems -> from $fromPosition to $toPosition" }
        coroutineScope.launch {
            queueRepository.swapItems(fromPosition, toPosition)
        }
    }

    override fun setVoice(voiceInfo: VoiceInfo) {
        logger.i { "setVoice -> '${voiceInfo.name}' (${voiceInfo.id.value})" }
        coroutineScope.launch {
            settingsRepository.setVoice(voiceInfo)
            val currentState = _playerState.value
            val currentChapter = currentState.currentChapter
            if (currentChapter != null && (audioTts.isRunning || currentState.isPlaying)) {
                logger.i { "Re-starting audio for new voice: '${voiceInfo.name}'" }
                val chapterText = chapterRepository.chapterText(currentChapter.uid)
                audioTts.applySettingsAndRestart(
                    scope = coroutineScope,
                    text = chapterText,
                    positionMs = currentState.timeElapsed.inWholeMilliseconds,
                    sentenceIndex = currentState.currentSentenceIndex,
                    keepPaused = audioTts.isPaused.value,
                    onProgress = { sentenceIndex, pos, totalMs ->
                        persistProgressThrottled(currentChapter.uid, sentenceIndex, pos, totalMs)
                    },
                    onFinished = { next() },
                    onError = { error -> logger.e(error) { "Playback failed after voice change" } }
                )
            }
        }
    }

    override fun setSpeed(speed: Float) {
        val clampedSpeed = speed.coerceIn(0.25f, 3.0f)
        logger.i { "setSpeed -> requested: $speed, clamped: $clampedSpeed" }
        coroutineScope.launch {
            settingsRepository.setSpeed(clampedSpeed)
            val currentState = _playerState.value
            val currentChapter = currentState.currentChapter
            if (currentChapter != null && (audioTts.isRunning || currentState.isPlaying)) {
                logger.i { "Re-starting audio for new speed: $clampedSpeed" }
                val chapterText = chapterRepository.chapterText(currentChapter.uid)
                audioTts.applySettingsAndRestart(
                    scope = coroutineScope,
                    text = chapterText,
                    positionMs = currentState.timeElapsed.inWholeMilliseconds,
                    sentenceIndex = currentState.currentSentenceIndex,
                    keepPaused = audioTts.isPaused.value,
                    onProgress = { sentenceIndex, pos, totalMs ->
                        persistProgressThrottled(currentChapter.uid, sentenceIndex, pos, totalMs)
                    },
                    onFinished = { next() },
                    onError = { error -> logger.e(error) { "Playback failed after speed change" } }
                )
            }
        }
    }

    override fun increaseSpeedBy(step: Float) {
        val currentSpeed = _playerState.value.playbackSpeed
        logger.i { "increaseSpeedBy -> current: $currentSpeed, step: $step" }
        setSpeed(currentSpeed + step)
    }

    override fun decreaseSpeedBy(step: Float) {
        val currentSpeed = _playerState.value.playbackSpeed
        logger.i { "decreaseSpeedBy -> current: $currentSpeed, step: $step" }
        setSpeed(currentSpeed - step)
    }

    override fun release() {
        logger.i { "release() called" }
        audioTts.release()
        coroutineScope.cancel()
    }
}