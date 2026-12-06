package com.kmp.written.domain.player

import com.kmp.written.domain.models.VoiceInfo
import com.kmp.written.domain.player.models.ChapterPlayerState
import com.kmp.written.domain.player.models.PlayerChapter
import kotlinx.coroutines.flow.StateFlow
import kotlin.time.Duration

interface ChapterPlayer {

    /**
     * A StateFlow that emits the [ChapterPlayerState] as controls invoked on this player.
     */
    val playerState: StateFlow<ChapterPlayerState>

    /**
     * Adding one to the queue
     */
    fun addToQueue(chapter: PlayerChapter)

    /**
     * Adding more than one chapter to the queue
     */
    fun addToQueue(chapters: List<PlayerChapter>)

    /**
     * Flushes the queue
     */
    fun removeAllFromQueue()

    /**
     * Plays/resumes the last played(current) chapter
     */
    fun play()

    /**
     * Plays a given chapter
     */
    fun play(chapter: PlayerChapter)

    /**
     * Plays a list of chapters
     */
    fun play(chapters: List<PlayerChapter>)

    /**
     * Pauses the currently played chapter
     */
    fun pause()

    /**
     * Stops the currently played chapter
     */
    fun stop()

    /**
     * Plays another chapter in the queue (if available)
     */
    fun next()

    /**
     * Plays the previous chapter in the queue (if available). Or if a chapter is currently
     * playing this will start the episode from the beginning.
     */
    fun previous()

    /**
     * Advances the currently played chapter by a given time interval specified in [duration]
     */
    fun advanceBy(duration: Duration)

    /**
     * Rewinds a currently played chapter by a given time interval specified in [duration]
     */
    fun rewindBy(duration: Duration)

    /**
     * Signal that the user started seeking
     */
    fun onSeekingStarted()

    /**
     * Seeks to a given time interval specified in [duration]
     */
    fun onSeekingFinished(duration: Duration)

    /**
     * Seeks directly to the start of the sentence at [sentenceIndex]
     */
    fun onSeekingFinished(sentenceIndex: Int)

    /**
     * Jumps directly to a chapter in the existing active queue without clearing the queue
     */
    fun seekToChapter(chapter: PlayerChapter)

    /**
     * Swaps the positions of two items in the queue
     */
    fun swapQueueItems(fromPosition: Int, toPosition: Int)

    /**
     * Sets the playback speed factor (e.g., 1.0f, 1.25f, 1.5f).
     */
    fun setSpeed(speed: Float)

    /**
     * Sets the voice of the speaker in player
     */
    fun setVoice(voiceInfo: VoiceInfo)

    /**
     * Increases the speed of the player playback by [step]
     */
    fun increaseSpeedBy(step: Float = 0.25f)

    /**
     * Decreases the speed of the player playback by [step]
     */
    fun decreaseSpeedBy(step: Float = 0.25f)

    /**
     * Releases all resources associated with this player.
     */
    fun release()

}