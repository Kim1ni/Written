package com.kmp.written.domain.player

import co.touchlab.kermit.Logger
import com.kmp.written.domain.models.ChapterInfoId
import com.kmp.written.domain.models.VoiceInfo
import com.kmp.written.domain.player.models.ChapterPlayerState
import com.kmp.written.domain.player.models.PlayerChapter
import com.kmp.written.domain.player.models.toPlayerChapter
import com.kmp.written.domain.player.pipeline.TtsAudioPipeline
import com.kmp.written.domain.repositories.ChapterRepository
import com.kmp.written.domain.repositories.QueueRepository
import com.kmp.written.domain.repositories.SettingsRepository
import com.kmp.written.domain.tts.models.TtsConfig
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
import kotlinx.coroutines.flow.first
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
    private val settingsRepository: SettingsRepository,
    private val queueRepository: QueueRepository,
) : ChapterPlayer {

    private val logger = Logger.withTag("ChapterPlayerImpl")
    private val coroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _playerState = MutableStateFlow(ChapterPlayerState())
    private var lastPersistedMs = 0L

    init {
        coroutineScope.launch {
            combine(
                queueRepository.peek(),
                queueRepository.observeQueue(),
                audioTts.isPlaying,
                audioTts.isSeeking,
                audioTts.timeElapsed,
                audioTts.totalDuration,
                settingsRepository.getSpeed(),
                settingsRepository.getVoice()
            ) { currentChapter, queue, isPlaying, isSeeking, timeElapsed, totalDuration, playbackSpeed, selectedVoice ->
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

                val totalChapters = queue.size.coerceAtLeast(1)
                val currentChapterIdx = currentChapter?.index ?: 0

                ChapterPlayerState(
                    currentChapter = currentChapter,
                    queue = queue,
                    isPlaying = isPlaying,
                    isSeeking = isSeeking,
                    playbackVoice = selectedVoice,
                    timeElapsed = effectiveTimeElapsed,
                    totalDuration = effectiveTotalDuration,
                    playbackSpeed = playbackSpeed,
                    sentences = audioTts.sentencesList.value,
                    currentSentenceIndex = audioTts.currentSentenceIndex.value,
                    currentChapterIndex = currentChapterIdx,
                    totalChaptersInBook = totalChapters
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
        coroutineScope.launch {
            val chapterText = chapterRepository.chapterText(currentChapter.uid)
            val voice = currentState.playbackVoice ?: throw VoiceUnavailable()
            val speed = currentState.playbackSpeed
            val config = TtsConfig(voice, speed)

            logger.i { "Starting playback for chapter: '${currentChapter.title}' (${chapterText.length} chars) with voice '${voice.name}' @ ${speed}x" }

            audioTts.playText(
                scope = coroutineScope,
                text = chapterText,
                positionMs = _playerState.value.timeElapsed.inWholeMilliseconds,
                config = config,
                onProgress = { sentenceIndex, positionMs, totalMs ->
                    persistProgressThrottled(currentChapter.uid, sentenceIndex, positionMs, totalMs)
                },
                onFinished = {
                    logger.i { "Playback finished for chapter '${currentChapter.title}'. Advancing to next..." }
                    next()
                }
            )
        }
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

            logger.i { "Enqueuing ${remainingPlayerChapters.size} chapters starting from index ${chapter.index}" }
            play(remainingPlayerChapters)
        }
    }

    override fun play(chapters: List<PlayerChapter>) {
        logger.i { "play(chapters) called -> ${chapters.size} chapters" }
        if (chapters.isEmpty()) return

        coroutineScope.launch {
            val currentState = _playerState.value

            queueRepository.enqueue(chapters)
            val targetChapter = chapters.first()
            val chapterText = chapterRepository.chapterText(targetChapter.uid)

            val voice = currentState.playbackVoice ?: throw VoiceUnavailable()
            val speed = currentState.playbackSpeed
            val config = TtsConfig(voice, speed)

            logger.i { "Playing first chapter in list: '${targetChapter.title}' (${chapterText.length} chars)" }

            audioTts.playText(
                scope = coroutineScope,
                text = chapterText,
                positionMs = 0L,
                config = config,
                onProgress = { sentenceIndex, positionMs, totalMs ->
                    persistProgressThrottled(targetChapter.uid, sentenceIndex, positionMs, totalMs)
                },
                onFinished = {
                    logger.i { "Playback finished for target chapter '${targetChapter.title}'. Advancing..." }
                    next()
                }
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
            val currentState = _playerState.value

            val nextChapter = queueRepository.stepNext()
            if (nextChapter != null) {
                logger.i { "Stepped to next chapter in queue: '${nextChapter.title}'" }
                val chapterText = chapterRepository.chapterText(nextChapter.uid)

                val voice = currentState.playbackVoice ?: throw VoiceUnavailable()
                val speed = currentState.playbackSpeed
                val config = TtsConfig(voice, speed)

                audioTts.playText(
                    scope = coroutineScope,
                    text = chapterText,
                    positionMs = 0L,
                    config = config,
                    onProgress = { sentenceIndex, positionMs, totalMs ->
                        persistProgressThrottled(nextChapter.uid, sentenceIndex, positionMs, totalMs)
                    },
                    onFinished = { next() }
                )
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
                    val chapterText = chapterRepository.chapterText(previousChapter.uid)

                    val voice = currentState.playbackVoice ?: throw VoiceUnavailable()
                    val speed = currentState.playbackSpeed
                    val config = TtsConfig(voice, speed)

                    audioTts.playText(
                        scope = coroutineScope,
                        text = chapterText,
                        positionMs = 0L,
                        config = config,
                        onProgress = { sentenceIndex, positionMs, totalMs ->
                            persistProgressThrottled(previousChapter.uid, sentenceIndex, positionMs, totalMs)
                        },
                        onFinished = { next() }
                    )
                } else {
                    logger.i { "No previous chapter. Rewinding current chapter to 0s." }
                    onSeekingFinished(Duration.ZERO)
                }
            }
        }
    }

    override fun advanceBy(duration: Duration) {
        val currentMs = _playerState.value.timeElapsed.inWholeMilliseconds
        val targetMs = (currentMs + duration.inWholeMilliseconds).coerceAtMost(_playerState.value.totalDuration.inWholeMilliseconds)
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
        logger.i { "onSeekingFinished(duration: ${duration}) called" }
        audioTts.onSeekingFinished()
        val playerState = _playerState.value
        val currentChapter = playerState.currentChapter ?: run {
            logger.w { "onSeekingFinished called but currentChapter is null" }
            return
        }
        coroutineScope.launch {
            val chapterText = chapterRepository.chapterText(currentChapter.uid)
            val voice = settingsRepository.getVoice().first()
            val speed = settingsRepository.getSpeed().first()
            val config = TtsConfig(voice, speed)

            logger.i { "Seeking finished to ${duration.inWholeMilliseconds}ms for chapter '${currentChapter.title}'" }

            audioTts.playText(
                scope = coroutineScope,
                text = chapterText,
                positionMs = duration.inWholeMilliseconds,
                config = config,
                onProgress = { sentenceIndex, positionMs, totalMs ->
                    persistProgressThrottled(currentChapter.uid, sentenceIndex, positionMs, totalMs)
                },
                onFinished = { next() }
            )
        }
    }

    override fun seekToSentence(sentenceIndex: Int) {
        val startMs = audioTts.getSentenceStartMs(sentenceIndex)
        logger.i { "seekToSentence($sentenceIndex) -> startMs: $startMs" }
        onSeekingFinished(startMs.milliseconds)
    }

    override fun setVoice(voiceInfo: VoiceInfo) {
        logger.i { "setVoice -> '${voiceInfo.name}' (${voiceInfo.id.value})" }
        coroutineScope.launch {
            settingsRepository.setVoice(voiceInfo)
        }
    }

    override fun setSpeed(speed: Float) {
        val clampedSpeed = speed.coerceIn(0.25f, 3.0f)
        logger.i { "setSpeed -> requested: $speed, clamped: $clampedSpeed" }
        coroutineScope.launch {
            settingsRepository.setSpeed(clampedSpeed)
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

private class VoiceUnavailable : Exception("Voice not available")
