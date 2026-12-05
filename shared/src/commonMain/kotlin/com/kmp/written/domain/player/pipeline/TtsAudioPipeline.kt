package com.kmp.written.domain.player.pipeline

import co.touchlab.kermit.Logger
import com.kmp.written.domain.player.audio.AudioSink
import com.kmp.written.domain.player.tts.TtsEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.channels.produce
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlin.concurrent.Volatile
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

private class Chunk(val index: Int, val pcm: ByteArray, val sampleRate: Int)

class TtsAudioPipeline(
    private val engine: TtsEngine,
    private val sink: AudioSink,
    private val sentenceSplitter: SentenceSplitter,
) {
    private val logger = Logger.withTag("TtsAudioPipeline")
    private val pipelineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** The one job allowed to write end-of-playback state. Everything else is stale. */
    @Volatile
    private var job: Job? = null

    @Volatile
    private var sentences: List<TimelineSentence> = emptyList()

    // ---------------------------------------------------------------------
    // Source-of-truth flags. Independent facts, each with a single owner.
    // ---------------------------------------------------------------------

    /** A playback job is live (includes buffering and paused). */
    private val _active = MutableStateFlow(false)

    /** User pressed pause. */
    private val _paused = MutableStateFlow(false)

    /** Waiting for the first PCM chunk after a (re)start. */
    private val _buffering = MutableStateFlow(false)

    /** Slider drag / sentence tap in progress. Owned by the UI via onSeekingStarted/Finished. */
    private val _manualSeeking = MutableStateFlow(false)

    // ---------------------------------------------------------------------
    // Derived state. Nothing writes to these directly.
    // ---------------------------------------------------------------------

    val isPaused: StateFlow<Boolean> = _paused.asStateFlow()

    val isPlaying: StateFlow<Boolean> = combine(_active, _paused) { active, paused ->
        active && !paused
    }.stateIn(
        scope = pipelineScope,
        started = SharingStarted.Eagerly,
        initialValue = false
    )

    /**
     * True during:
     * 1. Manual slider dragging / sentence tapping.
     * 2. Synthesis buffering (waiting for the first PCM chunk).
     * 3. TTS engine model loading / voice switching.
     */
    val isSeeking: StateFlow<Boolean> = combine(
        _manualSeeking,
        _buffering,
        engine.isInitializing
    ) { manual, buffering, initializing ->
        manual || buffering || initializing
    }.stateIn(
        scope = pipelineScope,
        started = SharingStarted.Eagerly,
        initialValue = false
    )

    private val _timeElapsed = MutableStateFlow(Duration.ZERO)
    val timeElapsed: StateFlow<Duration> = _timeElapsed.asStateFlow()

    private val _totalDuration = MutableStateFlow(Duration.ZERO)
    val totalDuration: StateFlow<Duration> = _totalDuration.asStateFlow()

    private val _sentencesList = MutableStateFlow<List<String>>(emptyList())
    val sentencesList: StateFlow<List<String>> = _sentencesList.asStateFlow()

    private val _currentSentenceIndex = MutableStateFlow(0)
    val currentSentenceIndex: StateFlow<Int> = _currentSentenceIndex.asStateFlow()

    val isRunning: Boolean get() = job?.isActive == true

    /**
     * Immediately stops running playback, flushes audio buffers, and restarts playback of [text]
     * at [sentenceIndex] / [positionMs] with updated engine settings.
     */
    fun applySettingsAndRestart(
        scope: CoroutineScope,
        text: String,
        positionMs: Long,
        sentenceIndex: Int,
        keepPaused: Boolean = false,
        onProgress: (sentenceIndex: Int, positionMs: Long, totalMs: Long) -> Unit = { _, _, _ -> },
        onFinished: () -> Unit = {},
        onError: (Throwable) -> Unit = {},
    ) {
        stop(preserveTime = true)
        playText(
            scope = scope,
            text = text,
            positionMs = positionMs,
            keepPaused = keepPaused,
            targetSentenceIndex = sentenceIndex,
            onProgress = onProgress,
            onFinished = onFinished,
            onError = onError
        )
    }

    /**
     * Starts (or restarts) playback of [text] from [positionMs].
     *
     * @param keepPaused if true, the new run starts paused (use for seeking while paused).
     *                   Default false: playback starts/resumes immediately.
     */
    fun playText(
        scope: CoroutineScope,
        text: String,
        positionMs: Long,
        keepPaused: Boolean = false,
        targetSentenceIndex: Int? = null,
        onProgress: (sentenceIndex: Int, positionMs: Long, totalMs: Long) -> Unit = { _, _, _ -> },
        onFinished: () -> Unit = {},
        onError: (Throwable) -> Unit = {},
    ) {
        val previous = job

        // LAZY so `job` is assigned before the body can run.
        val newJob = scope.launch(Dispatchers.Default, start = CoroutineStart.LAZY) {
            val me = coroutineContext.job

            // Wait for the old coroutine to be fully done so it can't write anything after us.
            previous?.join()
            // Another playText() call replaced us while we waited (rapid taps): bail out.
            if (job !== me) return@launch

            sink.flush() // drop anything the old job wrote after our first flush
            if (keepPaused) sink.pause() else sink.resume()

            // Only the current job may end the playback state.
            fun finishIfCurrent() {
                if (job === me) {
                    _active.value = false
                    _paused.value = false
                    _buffering.value = false
                }
            }

            try {
                val list = sentenceSplitter.split(text)
                sentences = list
                _sentencesList.value = list.map { it.text }
                if (list.isEmpty()) {
                    _currentSentenceIndex.value = 0
                    finishIfCurrent()
                    onFinished()
                    return@launch
                }

                val startIdx = if (targetSentenceIndex != null && targetSentenceIndex in list.indices) {
                    targetSentenceIndex
                } else {
                    indexAt(list, positionMs)
                }

                val startPositionMs = if (targetSentenceIndex != null && targetSentenceIndex in list.indices) {
                    startOf(list, startIdx)
                } else {
                    positionMs
                }

                val initialTotal = totalDurationMs(list)
                _totalDuration.value = initialTotal.milliseconds
                _currentSentenceIndex.value = startIdx

                if (!_manualSeeking.value) {
                    onProgress(startIdx, startPositionMs, initialTotal)
                }

                coroutineScope {
                    for (chunk in synthesizeSentencesInBg(list, startIdx)) {
                        // First audio is ready: buffering is over, even if we're paused.
                        if (job === me) _buffering.value = false
                        playChunk(
                            chunk = chunk,
                            startIdx = startIdx,
                            positionMs = startPositionMs,
                            sentences = list,
                            onProgress = onProgress,
                        )
                    }                }

                sink.drain()
                if (job !== me) return@launch // superseded while draining: stay silent

                if (!_manualSeeking.value) {
                    val finalTotal = totalDurationMs(list)
                    _timeElapsed.value = finalTotal.milliseconds
                    onProgress(list.lastIndex.coerceAtLeast(0), finalTotal, finalTotal)
                }
                finishIfCurrent()
                onFinished()
            } catch (e: CancellationException) {
                // stop()/playText() already reset state. If we were cancelled from outside
                // (parent scope), we're still current and must reset it ourselves.
                finishIfCurrent()
                throw e
            } catch (e: Exception) {
                logger.e(e) { "Playback failed" }
                val wasCurrent = job === me
                finishIfCurrent()
                if (wasCurrent) onError(e)
            }
        }

        job = newJob
        previous?.cancel()
        sink.flush()

        // Order matters: set buffering BEFORE clearing manualSeeking so isSeeking
        // never dips to false between a seek ending and buffering starting.
        _buffering.value = true
        _active.value = true
        _paused.value = keepPaused
        _manualSeeking.value = false
        _timeElapsed.value = positionMs.milliseconds

        newJob.start()
    }

    fun pause() {
        if (!isRunning) return
        _paused.value = true
        sink.pause()
    }

    fun resume() {
        if (!isRunning) return
        _paused.value = false
        sink.resume()
    }

    fun stop(preserveTime: Boolean = false) {
        val old = job
        job = null // mark stale first so the old job's finishIfCurrent() is a no-op
        old?.cancel()
        sink.flush()
        _active.value = false
        _paused.value = false
        _buffering.value = false
        // Deliberately NOT touching _manualSeeking: the UI owns it.
        if (!preserveTime) {
            _timeElapsed.value = Duration.ZERO
            sentences = emptyList()
            _sentencesList.value = emptyList()
            _currentSentenceIndex.value = 0
        }
    }

    fun getSentenceStartMs(index: Int): Long = startOf(sentences, index)

    fun onSeekingStarted() {
        _manualSeeking.value = true
    }

    /** Only needed when a seek is abandoned without calling playText(). playText() clears it itself. */
    fun onSeekingFinished() {
        _manualSeeking.value = false
    }

    fun release() {
        stop()
        sink.release()
        pipelineScope.cancel()
    }

    // ---------------------------------------------------------------------
    // Internals
    // ---------------------------------------------------------------------

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun CoroutineScope.synthesizeSentencesInBg(
        list: List<TimelineSentence>,
        startIdx: Int,
    ): ReceiveChannel<Chunk> = produce(Dispatchers.Default, capacity = 2) {
        var consecutiveFailures = 0
        for (i in startIdx until list.size) {
            val (pcm, rate) = try {
                val result = engine.synthesize(list[i].text)
                consecutiveFailures = 0
                result
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                consecutiveFailures++
                logger.e(e) { "Failed to synthesize sentence $i ('${list[i].text.take(30)}...')" }
                if (consecutiveFailures >= 3 || e is IllegalStateException || e is IllegalArgumentException) {
                    logger.e { "Aborting TTS synthesis due to engine error: ${e.message}" }
                    throw e // surfaces through coroutineScope to onError instead of looking like a finish
                }
                list[i].durationMs = 0 // no audio for this sentence: don't leave a gap in the timeline
                continue
            }
            list[i].durationMs = pcmToMs(pcm.size, rate)
            send(Chunk(i, pcm, rate))
        }
    }

    private suspend fun playChunk(
        chunk: Chunk,
        startIdx: Int,
        positionMs: Long,
        sentences: List<TimelineSentence>,
        onProgress: (sentenceIndex: Int, positionMs: Long, totalMs: Long) -> Unit,
    ) {
        _paused.first { !it }
        currentCoroutineContext().ensureActive()

        // Computed once per chunk instead of several times per 4 KB slice.
        val sentenceStartMs = startOf(sentences, chunk.index)
        val totalMs = totalDurationMs(sentences)
        _totalDuration.value = totalMs.milliseconds

        val pcm = chunk.pcm
        val rate = chunk.sampleRate
        val sliceSize = 4096

        var off = 0
        if (chunk.index == startIdx && positionMs > sentenceStartMs) {
            val offsetMs = positionMs - sentenceStartMs
            off = msToPcmBytes(offsetMs, rate).coerceIn(0, pcm.size)
        }

        while (off < pcm.size) {
            _paused.first { !it }
            currentCoroutineContext().ensureActive()

            val len = minOf(sliceSize, pcm.size - off)

            val elapsedMs = sentenceStartMs + pcmToMs(off, rate)
            _timeElapsed.value = elapsedMs.milliseconds
            _currentSentenceIndex.value = chunk.index
            onProgress(chunk.index, elapsedMs, totalMs)

            sink.write(pcm.copyOfRange(off, off + len), rate)
            off += len
        }

        val sentenceEndMs = sentenceStartMs + pcmToMs(pcm.size, rate)
        _timeElapsed.value = sentenceEndMs.milliseconds
        onProgress(chunk.index, sentenceEndMs, totalMs)
    }

    private fun totalDurationMs(list: List<TimelineSentence>): Long =
        list.sumOf { it.durationMs }

    private fun startOf(list: List<TimelineSentence>, index: Int): Long =
        list.take(index).sumOf { it.durationMs }

    private fun indexAt(list: List<TimelineSentence>, timeMs: Long): Int {
        var t = 0L
        for ((i, s) in list.withIndex()) {
            t += s.durationMs
            if (t > timeMs) return i
        }
        return list.lastIndex.coerceAtLeast(0)
    }

    companion object {
        /** Converts 16-bit mono PCM byte count into duration in milliseconds. */
        private fun pcmToMs(bytes: Int, sampleRate: Int): Long =
            bytes * 1000L / (sampleRate * 2)

        /** Converts duration in milliseconds to 16-bit aligned PCM byte count. */
        private fun msToPcmBytes(ms: Long, sampleRate: Int): Int {
            val raw = (ms * sampleRate * 2 / 1000L).toInt()
            return (raw / 2) * 2
        }
    }
}