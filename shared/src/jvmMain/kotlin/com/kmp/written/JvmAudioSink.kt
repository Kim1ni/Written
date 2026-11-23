package com.kmp.written

import com.kmp.written.domain.player.audio.AudioSink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.DataLine
import javax.sound.sampled.SourceDataLine

class JvmAudioSink : AudioSink {

    private var line: SourceDataLine? = null
    private var currentSampleRate: Int = -1

    private fun configureLine(sampleRate: Int) {
        if (line != null && currentSampleRate == sampleRate) return

        release()

        val format = AudioFormat(sampleRate.toFloat(), 16, 1, true, false)
        val info = DataLine.Info(SourceDataLine::class.java, format)
        val dataLine = AudioSystem.getLine(info) as SourceDataLine
        dataLine.open(format)
        dataLine.start()

        line = dataLine
        currentSampleRate = sampleRate
    }

    override suspend fun write(pcm: ByteArray, sampleRate: Int) = withContext(Dispatchers.IO) {
        configureLine(sampleRate)

        val dataLine = line ?: return@withContext
        if (!dataLine.isActive) {
            dataLine.start()
        }

        var offset = 0
        while (offset < pcm.size) {
            val written = dataLine.write(pcm, offset, pcm.size - offset)
            if (written <= 0) break
            offset += written
        }
    }

    override suspend fun drain() = withContext(Dispatchers.IO) {
        line?.drain()
        Unit
    }

    override fun pause() {
        line?.stop()
    }

    override fun resume() {
        line?.start()
    }

    override fun flush() {
        line?.flush()
    }

    override fun release() {
        line?.stop()
        line?.close()
        line = null
        currentSampleRate = -1
    }
}
