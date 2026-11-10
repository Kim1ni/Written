package com.kmp.written

import android.net.Uri
import android.os.Looper
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.media3.common.SimpleBasePlayer.MediaItemData
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.kmp.written.domain.player.ChapterPlayer
import com.kmp.written.domain.player.models.PlayerChapter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.io.File
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(UnstableApi::class)
class WrittenSimpleBasePlayer(
    private val chapterPlayer: ChapterPlayer
) : SimpleBasePlayer(Looper.getMainLooper()) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    init {
        scope.launch {
            chapterPlayer.playerState
                .distinctUntilChanged { old, new ->
                    old.isPlaying == new.isPlaying &&
                            old.isSeeking == new.isSeeking &&
                            old.currentChapter?.uid == new.currentChapter?.uid &&
                            old.queue.size == new.queue.size &&
                            old.playbackSpeed == new.playbackSpeed &&
                            old.timeElapsed.inWholeSeconds == new.timeElapsed.inWholeSeconds &&
                            old.totalDuration.inWholeSeconds == new.totalDuration.inWholeSeconds
                }
                .collect {
                    invalidateState()
                }
        }
    }

    override fun getState(): State {
        val currentState = chapterPlayer.playerState.value
        val currentChapter = currentState.currentChapter
        val queue = currentState.queue

        val currentDurationUs = currentState.totalDuration.inWholeMicroseconds.takeIf { it > 0L }

        val items = (queue.ifEmpty { listOfNotNull(currentChapter) }).map { chapter ->
            val durationUs = if (chapter.uid == currentChapter?.uid && currentDurationUs != null) {
                currentDurationUs
            } else null
            chapter.toMediaItemData(durationUs)
        }

        val currentMediaItemIndex = if (currentChapter != null) {
            items.indexOfFirst { (it.uid as? String) == currentChapter.uid.value }.coerceAtLeast(0)
        } else 0

        val commandsBuilder = Player.Commands.Builder()
            .addAll(
                COMMAND_PLAY_PAUSE,
                COMMAND_PREPARE,
                COMMAND_STOP,
                COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM,
                COMMAND_SEEK_BACK,
                COMMAND_SEEK_FORWARD,
                COMMAND_SEEK_TO_NEXT,
                COMMAND_SEEK_TO_PREVIOUS,
                COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
                COMMAND_SET_SPEED_AND_PITCH,
                COMMAND_GET_CURRENT_MEDIA_ITEM,
                COMMAND_GET_TIMELINE,
                COMMAND_GET_METADATA,
                COMMAND_GET_AUDIO_ATTRIBUTES
            )

        if (items.isNotEmpty() && currentMediaItemIndex < items.lastIndex) {
            commandsBuilder.add(COMMAND_SEEK_TO_NEXT)
        }
        if (items.isNotEmpty() && currentMediaItemIndex > 0) {
            commandsBuilder.add(COMMAND_SEEK_TO_PREVIOUS)
        }
        val availableCommands = commandsBuilder.build()

        val activeMetadata = if (currentChapter != null) {
            val artworkUri = currentChapter.bookCoverFilePath.takeIf { it.isNotBlank() }?.let { path ->
                when {
                    path.startsWith("http://") || path.startsWith("https://") || path.startsWith("content://") -> path.toUri()
                    else -> {
                        val file = File(path)
                        if (file.exists()) Uri.fromFile(file) else null
                    }
                }
            }
            MediaMetadata.Builder()
                .setTitle(currentChapter.title)
                .setArtist(currentChapter.bookAuthors.joinToString(", "))
                .setAlbumTitle(currentChapter.bookName)
                .setArtworkUri(artworkUri)
                .setIsPlayable(true)
                .build()
        } else MediaMetadata.EMPTY

        val playbackState = when {
            currentState.isSeeking -> STATE_BUFFERING
            currentChapter != null -> STATE_READY
            queue.isNotEmpty() -> STATE_ENDED
            else -> STATE_IDLE
        }

        val posMs = currentState.timeElapsed.inWholeMilliseconds
        val posSupplier = if (currentState.isPlaying) {
            PositionSupplier.getExtrapolating(posMs, currentState.playbackSpeed)
        } else {
            PositionSupplier.getConstant(posMs)
        }

        return State.Builder()
            .setAvailableCommands(availableCommands)
            .setPlayWhenReady(currentState.isPlaying, PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            .setPlaybackState(playbackState)
            .setPlaylist(items)
            .setPlaylistMetadata(activeMetadata)
            .setCurrentMediaItemIndex(currentMediaItemIndex)
            .setContentPositionMs(posSupplier)
            .setSeekBackIncrementMs(10_000L)
            .setSeekForwardIncrementMs(10_000L)
            .setPlaybackParameters(PlaybackParameters(currentState.playbackSpeed))
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                    .setUsage(C.USAGE_MEDIA)
                    .build()
            )
            .build()
    }

    override fun handlePrepare(): ListenableFuture<*> {
        chapterPlayer.play()
        return Futures.immediateVoidFuture()
    }

    override fun handleSetPlayWhenReady(playWhenReady: Boolean): ListenableFuture<*> {
        if (playWhenReady) {
            chapterPlayer.play()
        } else {
            chapterPlayer.pause()
        }
        return Futures.immediateVoidFuture()
    }

    override fun handleSetPlaybackParameters(playbackParameters: PlaybackParameters): ListenableFuture<*> {
        chapterPlayer.setSpeed(playbackParameters.speed)
        return Futures.immediateVoidFuture()
    }

    override fun handleSeek(
        mediaItemIndex: Int,
        positionMs: Long,
        seekCommand: Int
    ): ListenableFuture<*> {
        val currentState = chapterPlayer.playerState.value
        val currentChapter = currentState.currentChapter
        val queue = currentState.queue

        when (seekCommand) {
            COMMAND_SEEK_TO_NEXT, COMMAND_SEEK_TO_NEXT_MEDIA_ITEM -> chapterPlayer.next()
            COMMAND_SEEK_TO_PREVIOUS, COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> chapterPlayer.previous()
            COMMAND_SEEK_BACK -> chapterPlayer.rewindBy(10.seconds)
            COMMAND_SEEK_FORWARD -> chapterPlayer.advanceBy(10.seconds)
            else -> {
                val activeQueueIndex = if (currentChapter != null) queue.indexOfFirst { it.uid == currentChapter.uid } else -1
                if (mediaItemIndex != activeQueueIndex && mediaItemIndex in queue.indices) {
                    val target = queue[mediaItemIndex]
                    chapterPlayer.play(target)
                } else if (positionMs != C.TIME_UNSET) {
                    chapterPlayer.onSeekingFinished(positionMs.milliseconds)
                }
            }
        }
        return Futures.immediateVoidFuture()
    }

    override fun handleStop(): ListenableFuture<*> {
        chapterPlayer.stop()
        return Futures.immediateVoidFuture()
    }

    override fun handleRelease(): ListenableFuture<*> {
        scope.cancel()
        return Futures.immediateVoidFuture()
    }
}

@OptIn(UnstableApi::class)
private fun PlayerChapter.toMediaItemData(overrideDurationUs: Long? = null): MediaItemData {
    val artworkUri = this.bookCoverFilePath.takeIf { it.isNotBlank() }?.let { path ->
        when {
            path.startsWith("http://") || path.startsWith("https://") || path.startsWith("content://") -> path.toUri()
            else -> {
                val file = File(path)
                if (file.exists()) Uri.fromFile(file) else null
            }
        }
    }

    val metadata = MediaMetadata.Builder()
        .setTitle(this.title)
        .setArtist(this.bookAuthors.joinToString(", "))
        .setAlbumTitle(this.bookName)
        .setArtworkUri(artworkUri)
        .setIsPlayable(true)
        .build()

    val mediaItem = MediaItem.Builder()
        .setMediaId(this.uid.value)
        .setMediaMetadata(metadata)
        .build()

    val durationUs = overrideDurationUs ?: (this.duration?.inWholeMicroseconds ?: 0L).takeIf { it > 0L } ?: C.TIME_UNSET

    return MediaItemData.Builder(this.uid.value)
        .setMediaItem(mediaItem)
        .setMediaMetadata(metadata)
        .setDurationUs(durationUs)
        .setIsSeekable(true)
        .build()
}
