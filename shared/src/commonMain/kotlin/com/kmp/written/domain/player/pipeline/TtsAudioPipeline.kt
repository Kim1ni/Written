package com.kmp.written.domain.player.pipeline

import co.touchlab.kermit.Logger
import com.kmp.written.domain.audio.AudioSink
import com.kmp.written.domain.tts.TtsEngine
import com.kmp.written.domain.tts.models.TtsConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.channels.produce
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

private class Chunk(val index: Int, val pcm: ByteArray, val sampleRate: Int)

class TtsAudioPipeline(
    private val engine: TtsEngine,
    private val sink: AudioSink,
) {
    private val logger = Logger.withTag("TtsAudioPipeline")
    private var job: Job? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private val _isSeeking = MutableStateFlow(false)
    val isSeeking: StateFlow<Boolean> = _isSeeking.asStateFlow()

    private val _timeElapsed = MutableStateFlow(Duration.ZERO)
    val timeElapsed: StateFlow<Duration> = _timeElapsed.asStateFlow()

    private val _totalDuration = MutableStateFlow(Duration.ZERO)
    val totalDuration: StateFlow<Duration> = _totalDuration.asStateFlow()

    private val _sentencesList = MutableStateFlow<List<String>>(emptyList())
    val sentencesList: StateFlow<List<String>> = _sentencesList.asStateFlow()

    private val _currentSentenceIndex = MutableStateFlow(0)
    val currentSentenceIndex: StateFlow<Int> = _currentSentenceIndex.asStateFlow()

    private var sentences: List<TimelineSentence> = emptyList()

    val isRunning: Boolean get() = job?.isActive == true

    fun playText(
        scope: CoroutineScope,
        text: String,
        positionMs: Long,
        config: TtsConfig,
        onProgress: (sentenceIndex: Int, positionMs: Long, totalMs: Long) -> Unit = { _, _, _ -> },
        onFinished: () -> Unit = {},
    ) {
        stop(preserveTime = true)
        _isPaused.value = false
        _isPlaying.value = true
        _timeElapsed.value = positionMs.milliseconds

        job = scope.launch {
            try {
                val list = text.splitIntoTimelineSentences()
                sentences = list
                _sentencesList.value = list.map { it.text }
                if (list.isEmpty()) {
                    _isPlaying.value = false
                    _currentSentenceIndex.value = 0
                    onFinished()
                    return@launch
                }

                val totalMs = totalDurationMs(list)
                _totalDuration.value = totalMs.milliseconds
                _timeElapsed.value = positionMs.milliseconds

                val startIdx = indexAt(list, positionMs)
                _currentSentenceIndex.value = startIdx

                if (!_isSeeking.value) {
                    onProgress(startIdx, positionMs, totalMs)
                }

                coroutineScope {
                    val chunks = synthesizeSentencesInBg(list, startIdx, config)

                    for (chunk in chunks) {
                        playChunk(
                            chunk = chunk,
                            startIdx = startIdx,
                            positionMs = positionMs,
                            sentences = list,
                            onProgress = onProgress,
                        )
                    }
                }

                sink.drain()
                if (!_isSeeking.value) {
                    val finalTotal = totalDurationMs(list)
                    _timeElapsed.value = finalTotal.milliseconds
                    onProgress(list.lastIndex.coerceAtLeast(0), finalTotal, finalTotal)
                }
                _isPlaying.value = false
                onFinished()
            } catch (e: CancellationException) {
                _isPlaying.value = false
                throw e
            } catch (_: Exception) {
                _isPlaying.value = false
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun CoroutineScope.synthesizeSentencesInBg(
        list: List<TimelineSentence>,
        startIdx: Int,
        config: TtsConfig,
    ): ReceiveChannel<Chunk> = produce(Dispatchers.Default, capacity = 2) {
        var consecutiveFailures = 0
        for (i in startIdx until list.size) {
            val (pcm, rate) = try {
                val result = engine.synthesize(list[i].text, config)
                consecutiveFailures = 0
                result
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                consecutiveFailures++
                logger.e(e) { "Failed to synthesize sentence $i ('${list[i].text.take(30)}...')" }
                if (consecutiveFailures >= 3 || e is IllegalStateException || e is IllegalArgumentException) {
                    logger.e { "Aborting TTS synthesis due to engine error: ${e.message}" }
                    break
                }
                continue
            }
            list[i].durationMs = pcmToMs(pcm.size, rate)
            send(Chunk(i, pcm, rate))
        }
    }

    private suspend fun CoroutineScope.playChunk(
        chunk: Chunk,
        startIdx: Int,
        positionMs: Long,
        sentences: List<TimelineSentence>,
        onProgress: (sentenceIndex: Int, positionMs: Long, totalMs: Long) -> Unit,
    ) {
        _isPaused.first { !it }
        ensureActive()

        val sentenceStartMs = startOf(sentences, chunk.index)
        val pcm = chunk.pcm
        val rate = chunk.sampleRate
        val sliceSize = 4096

        var off = 0
        if (chunk.index == startIdx && positionMs > sentenceStartMs) {
            val offsetMs = positionMs - sentenceStartMs
            off = msToPcmBytes(offsetMs, rate).coerceIn(0, pcm.size)
        }

        while (off < pcm.size) {
            _isPaused.first { !it }
            ensureActive()

            val len = minOf(sliceSize, pcm.size - off)

            if (!_isSeeking.value) {
                val elapsedMs = sentenceStartMs + pcmToMs(off, rate)
                _timeElapsed.value = elapsedMs.milliseconds
                _totalDuration.value = totalDurationMs(sentences).milliseconds
                _currentSentenceIndex.value = chunk.index
                onProgress(chunk.index, elapsedMs, totalDurationMs(sentences))
            }

            val slice = pcm.copyOfRange(off, off + len)
            sink.write(slice, rate)
            off += len
        }

        if (!_isSeeking.value) {
            val sentenceEndMs = sentenceStartMs + pcmToMs(pcm.size, rate)
            _timeElapsed.value = sentenceEndMs.milliseconds
            onProgress(chunk.index, sentenceEndMs, totalDurationMs(sentences))
        }
    }

    fun pause() {
        _isPaused.value = true
        _isPlaying.value = false
        sink.pause()
    }

    fun resume() {
        _isPaused.value = false
        _isPlaying.value = true
        sink.resume()
    }

    fun stop(preserveTime: Boolean = false) {
        job?.cancel()
        job = null
        sink.flush()
        _isPaused.value = false
        _isPlaying.value = false
        if (!preserveTime) {
            _timeElapsed.value = Duration.ZERO
            sentences = emptyList()
            _sentencesList.value = emptyList()
            _currentSentenceIndex.value = 0
        }
    }

    fun getSentenceStartMs(index: Int): Long {
        return startOf(sentences, index)
    }

    fun onSeekingStarted() {
        _isSeeking.value = true
    }

    fun onSeekingFinished() {
        _isSeeking.value = false
    }

    fun release() {
        stop()
        sink.release()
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
