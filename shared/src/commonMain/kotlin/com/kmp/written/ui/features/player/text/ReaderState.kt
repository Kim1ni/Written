package com.kmp.written.ui.features.player.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

private val ChromeHideDelay = 2600.milliseconds

@Stable
class ReaderRoomStateMachine(
    initialState: ReaderState = ReaderState.Suspended.Idle,
) {
    var state: ReaderState by mutableStateOf(initialState)
        private set

    private var isPlaying by mutableStateOf(false)
    private var isSeeking by mutableStateOf(false)
    private var isCompleted by mutableStateOf(false)
    private var hasNextChapter by mutableStateOf(false)
    private var isTouched by mutableStateOf(false)
    private var isHovered by mutableStateOf(false)
    private var isDragged by mutableStateOf(false)
    private var isScrolling by mutableStateOf(false)

    // High-level UI-facing state ----

    val isRoomDark: Boolean
        get() = isPlaying && state !is ReaderState.Completed

    val isBulbFlickering: Boolean
        get() = isSeeking && isPlaying

    val showChrome: Boolean
        get() = !isPlaying || ((isTouched || isHovered) && !(isAutoScrollDetached && isScrolling))

    val progressAlphaTarget: Float
        get() = when {
            isPlaying && isAutoScrollDetached && isScrolling -> 0f
            isPlaying && !isTouched && !isHovered -> 0.45f
            else -> 1f
        }

    val showReturnPill: Boolean
        get() = state is ReaderState.Suspended.Detached

    val scrollDirection: Int
        get() = (state as? ReaderState.Suspended.Detached)?.scrollDirection ?: 0

    val isAutoScrollDetached: Boolean
        get() = state is ReaderState.Suspended.Detached

    val showEndCountdown: Boolean
        get() = state is ReaderState.Completed.Countdown

    // Transitions & external signals ----

    internal fun transitionTo(newState: ReaderState) {
        if (state != newState) {
            state.onExit(this)
            state = newState
            state.onEnter(this)
        }
    }

    internal fun onPlaybackStateChanged(
        isPlaying: Boolean,
        isSeeking: Boolean,
        isCompleted: Boolean,
        hasNextChapter: Boolean,
    ) {
        this.isPlaying = isPlaying
        this.isSeeking = isSeeking
        this.isCompleted = isCompleted
        this.hasNextChapter = hasNextChapter
        state.onPlaybackStateChanged(this, isPlaying, isSeeking, isCompleted, hasNextChapter)
    }

    internal fun onScrollStateChanged(isDragged: Boolean, isScrolling: Boolean, direction: Int) {
        this.isDragged = isDragged
        this.isScrolling = isScrolling || isDragged
        state.onScrollStateChanged(this, isDragged, isScrolling, direction)
    }

    internal fun onTouchChanged(isTouched: Boolean) {
        this.isTouched = isTouched
    }

    internal fun onHoverChanged(isHovered: Boolean) {
        this.isHovered = isHovered
    }

    fun onReattachSentence() {
        when {
            isSeeking -> transitionTo(ReaderState.Active.Seeking)
            isPlaying -> transitionTo(ReaderState.Active.Steady)
            else -> transitionTo(ReaderState.Suspended.Idle)
        }
    }

    fun onDismissCountdown() {
        if (state is ReaderState.Completed) {
            transitionTo(ReaderState.Suspended.Idle)
        }
    }
}

sealed interface ReaderState {
    fun onEnter(context: ReaderRoomStateMachine) {}
    fun onExit(context: ReaderRoomStateMachine) {}

    fun onPlaybackStateChanged(
        context: ReaderRoomStateMachine,
        isPlaying: Boolean,
        isSeeking: Boolean,
        isCompleted: Boolean,
        hasNextChapter: Boolean,
    ) {}

    fun onScrollStateChanged(
        context: ReaderRoomStateMachine,
        isDragged: Boolean,
        isScrolling: Boolean,
        direction: Int,
    ) {}

    sealed interface Active : ReaderState {
        data object Steady : Active {
            override fun onPlaybackStateChanged(
                context: ReaderRoomStateMachine,
                isPlaying: Boolean,
                isSeeking: Boolean,
                isCompleted: Boolean,
                hasNextChapter: Boolean,
            ) {
                when {
                    isCompleted && hasNextChapter && !isPlaying ->
                        context.transitionTo(Completed.Countdown)
                    isSeeking -> context.transitionTo(Seeking)
                    !isPlaying -> context.transitionTo(Suspended.Idle)
                }
            }

            override fun onScrollStateChanged(
                context: ReaderRoomStateMachine,
                isDragged: Boolean,
                isScrolling: Boolean,
                direction: Int,
            ) {
                // Only detach on user drag; programmatic auto-scroll also sets isScrolling = true.
                if (isDragged) {
                    context.transitionTo(Suspended.Detached(direction))
                }
            }
        }

        data object Seeking : Active {
            override fun onPlaybackStateChanged(
                context: ReaderRoomStateMachine,
                isPlaying: Boolean,
                isSeeking: Boolean,
                isCompleted: Boolean,
                hasNextChapter: Boolean,
            ) {
                when {
                    isCompleted && hasNextChapter && !isPlaying ->
                        context.transitionTo(Completed.Countdown)
                    !isSeeking && isPlaying -> context.transitionTo(Steady)
                    !isPlaying -> context.transitionTo(Suspended.Idle)
                }
            }

            override fun onScrollStateChanged(
                context: ReaderRoomStateMachine,
                isDragged: Boolean,
                isScrolling: Boolean,
                direction: Int,
            ) {
                if (isDragged) {
                    context.transitionTo(Suspended.Detached(direction))
                }
            }
        }
    }

    sealed interface Suspended : ReaderState {
        data object Idle : Suspended {
            override fun onPlaybackStateChanged(
                context: ReaderRoomStateMachine,
                isPlaying: Boolean,
                isSeeking: Boolean,
                isCompleted: Boolean,
                hasNextChapter: Boolean,
            ) {
                when {
                    isCompleted && hasNextChapter && !isPlaying ->
                        context.transitionTo(Completed.Countdown)
                    isSeeking -> context.transitionTo(Active.Seeking)
                    isPlaying -> context.transitionTo(Active.Steady)
                }
            }

            override fun onScrollStateChanged(
                context: ReaderRoomStateMachine,
                isDragged: Boolean,
                isScrolling: Boolean,
                direction: Int,
            ) {
                if (isDragged) {
                    context.transitionTo(Detached(direction))
                }
            }
        }

        data class Detached(val scrollDirection: Int) : Suspended {
            override fun onPlaybackStateChanged(
                context: ReaderRoomStateMachine,
                isPlaying: Boolean,
                isSeeking: Boolean,
                isCompleted: Boolean,
                hasNextChapter: Boolean,
            ) {
                when {
                    isCompleted && hasNextChapter && !isPlaying ->
                        context.transitionTo(Completed.Countdown)
                    isSeeking -> context.transitionTo(Active.Seeking)
                    !isPlaying -> context.transitionTo(Idle)
                }
            }

            override fun onScrollStateChanged(
                context: ReaderRoomStateMachine,
                isDragged: Boolean,
                isScrolling: Boolean,
                direction: Int,
            ) {
                // Keep direction synced (including 0 when the current sentence scrolls back into view).
                if (direction != scrollDirection) {
                    context.transitionTo(Detached(direction))
                }
            }
        }
    }

    sealed interface Completed : ReaderState {
        data object Countdown : Completed {
            override fun onPlaybackStateChanged(
                context: ReaderRoomStateMachine,
                isPlaying: Boolean,
                isSeeking: Boolean,
                isCompleted: Boolean,
                hasNextChapter: Boolean,
            ) {
                if (isPlaying && !isCompleted) {
                    context.transitionTo(Active.Steady)
                } else if (!isCompleted) {
                    context.transitionTo(Suspended.Idle)
                }
            }
        }
    }
}

@Composable
fun rememberReaderState(
    isPlaying: Boolean,
    isSeeking: Boolean,
    isCompleted: Boolean,
    hasNextChapter: Boolean,
    isDragged: Boolean,
    isScrolling: Boolean,
    scrollDirection: Int,
    isHovered: Boolean,
    touchCount: Int,
): ReaderRoomStateMachine {
    val machine = remember { ReaderRoomStateMachine() }

    LaunchedEffect(isPlaying, isSeeking, isCompleted, hasNextChapter) {
        machine.onPlaybackStateChanged(isPlaying, isSeeking, isCompleted, hasNextChapter)
    }

    LaunchedEffect(isDragged, isScrolling, scrollDirection) {
        machine.onScrollStateChanged(isDragged, isScrolling, scrollDirection)
    }

    LaunchedEffect(touchCount) {
        if (touchCount > 0) {
            machine.onTouchChanged(true)
            delay(ChromeHideDelay)
            machine.onTouchChanged(false)
        }
    }

    LaunchedEffect(isHovered) {
        machine.onHoverChanged(isHovered)
    }

    return machine
}