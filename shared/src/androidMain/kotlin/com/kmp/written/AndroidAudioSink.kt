package com.kmp.written

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.kmp.written.domain.player.audio.AudioSink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

class AndroidAudioSink : AudioSink {

    private var audioTrack: AudioTrack? = null
    private var currentSampleRate: Int = -1

    private fun configureAudioTrack(sampleRate: Int) {
        if (audioTrack != null && currentSampleRate == sampleRate) return

        release()

        val minBufferSize = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )

        val bufferSize = (minBufferSize * 2).coerceAtLeast(4096)

        audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setAllowedCapturePolicy(AudioAttributes.ALLOW_CAPTURE_BY_ALL)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bufferSize)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        currentSampleRate = sampleRate
        audioTrack?.play()
    }

    override suspend fun write(pcm: ByteArray, sampleRate: Int) = withContext(Dispatchers.IO) {
        configureAudioTrack(sampleRate)

        val track = audioTrack ?: return@withContext
        if (track.playState != AudioTrack.PLAYSTATE_PLAYING) {
            track.play()
        }

        var bytesWritten = 0
        while (bytesWritten < pcm.size) {
            val result = track.write(pcm, bytesWritten, pcm.size - bytesWritten)
            if (result < 0) break
            bytesWritten += result
        }
    }

    override suspend fun drain() = withContext(Dispatchers.IO) {
        val track = audioTrack ?: return@withContext
        while (track.playState == AudioTrack.PLAYSTATE_PLAYING && track.playbackHeadPosition < track.notificationMarkerPosition) {
            delay(50.milliseconds)
        }
    }

    override fun pause() {
        audioTrack?.pause()
    }

    override fun resume() {
        if (audioTrack?.playState != AudioTrack.PLAYSTATE_PLAYING) {
            audioTrack?.play()
        }
    }

    override fun flush() {
        audioTrack?.flush()
    }

    override fun release() {
        audioTrack?.stop()
        audioTrack?.release()
        audioTrack = null
        currentSampleRate = -1
    }
}