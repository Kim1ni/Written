package com.kmp.written.domain.player.audio

/**
 * Platform-agnostic interface for rendering raw audio output (typically 16-bit mono PCM).
 *
 * An [AudioSink] abstracts hardware audio playback across platforms (e.g., Android's `AudioTrack`
 * or JVM's `SourceDataLine`). It provides suspending methods for streaming raw PCM chunks
 * and controlling playback state.
 */
interface AudioSink {

    /**
     * Suspends until the provided PCM audio data is accepted and written into the underlying audio buffer.
     *
     * If the [sampleRate] differs from the currently active configuration, the sink will reconfigure
     * its underlying audio system before accepting the new data.
     *
     * This operation is cancellable via coroutine cancellation.
     *
     * @param pcm A byte array containing raw 16-bit PCM audio samples.
     * @param sampleRate The sample rate of the audio data in Hz (e.g., 22050, 24000, 44100).
     */
    suspend fun write(pcm: ByteArray, sampleRate: Int)

    /**
     * Suspends until all previously enqueued audio chunks in the sink buffer have completed
     * physical playback through the speaker or audio output device.
     *
     * Call this before ending playback or switching streams to ensure trailing audio is not truncated.
     */
    suspend fun drain()

    /**
     * Pauses current audio playback without clearing or discarding enqueued audio data from the buffer.
     *
     * Playback can be resumed from the current position using [resume].
     */
    fun pause()

    /**
     * Resumes audio playback that was previously paused by [pause].
     *
     * Has no effect if playback is already active or if no audio is queued.
     */
    fun resume()

    /**
     * Immediately discards all queued audio data in the buffer and unblocks any pending
     * calls to [write].
     *
     * Resets the playback position and leaves the sink clean and ready to receive new audio chunks.
     */
    fun flush()

    /**
     * Releases all native and platform hardware resources associated with this audio sink.
     *
     * After calling [release], the sink cannot accept further audio data and should no longer be used.
     */
    fun release()

}