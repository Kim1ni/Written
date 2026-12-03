package com.kmp.written.ui.components.models

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.material3.carousel.CarouselState
import com.kmp.written.ui.features.player.PlayerControlActions
import com.kmp.written.ui.navigation.AppState
import com.kmp.written.ui.navigation.Collections
import com.kmp.written.ui.navigation.Favorites
import com.kmp.written.ui.navigation.Home
import com.kmp.written.ui.navigation.Search
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

private const val SCROLL_DISTANCE = 200f

/**
 * An action performed by a user on the keyboard
 */
sealed interface KeyboardAction {
    val label: String
    suspend fun execute()
}

sealed interface ScrollableAction : KeyboardAction

class ScrollUp(
    val scrollableState: ScrollableState
) : ScrollableAction {
    override val label: String = "Scroll up"

    override suspend fun execute() {
        scrollableState.animateScrollBy(-SCROLL_DISTANCE)
    }
}

class ScrollDown(
    val scrollableState: ScrollableState
) : ScrollableAction {
    override val label: String = "Scroll down"

    override suspend fun execute() {
        scrollableState.animateScrollBy(SCROLL_DISTANCE)
    }
}

class ScrollLeft(
    val scrollableState: ScrollableState
) : ScrollableAction {
    override val label: String = "Scroll left"

    override suspend fun execute() {
        if (scrollableState is CarouselState) {
            val current = scrollableState.currentItem
            val target = (current - 1).coerceAtLeast(0)
            scrollableState.animateScrollToItem(target)
        } else {
            scrollableState.animateScrollBy(-SCROLL_DISTANCE)
        }
    }
}

class ScrollRight(
    val scrollableState: ScrollableState
) : ScrollableAction {
    override val label: String = "Scroll right"

    override suspend fun execute() {
        if (scrollableState is CarouselState) {
            val current = scrollableState.currentItem
            scrollableState.animateScrollToItem(current + 1)
        } else {
            scrollableState.animateScrollBy(SCROLL_DISTANCE)
        }
    }
}

sealed interface NavigableAction : KeyboardAction

class NavigateToHome(
    val appState: AppState
) : NavigableAction {
    override val label: String = "Navigate to Home"

    override suspend fun execute() {
        appState.navigateToTopLevel(Home)
    }
}

class NavigateToSearch(
    val appState: AppState
) : NavigableAction {
    override val label: String = "Navigate to Search"

    override suspend fun execute() {
        appState.navigateToTopLevel(Search)
    }
}

class NavigateToCollections(
    val appState: AppState
) : NavigableAction {
    override val label: String = "Navigate to Collections"

    override suspend fun execute() {
        appState.navigateToTopLevel(Collections)
    }
}

class NavigateToFavorites(
    val appState: AppState
) : NavigableAction {
    override val label: String = "Navigate to Favorites"

    override suspend fun execute() {
        appState.navigateToTopLevel(Favorites)
    }
}

class NavigateBack(
    val appState: AppState
) : NavigableAction {
    override val label: String = "Navigate Back"

    override suspend fun execute() {
        appState.navigateBack()
    }
}

sealed interface PlayableAction : KeyboardAction

class TogglePlayPause(
    val isPlaying: Boolean,
    val playerControlActions: PlayerControlActions
) : PlayableAction {
    override val label: String = if (isPlaying) "Pause" else "Play"

    override suspend fun execute() {
        if (isPlaying) {
            playerControlActions.onPausePress()
        } else {
            playerControlActions.onPlayPress()
        }
    }
}

class Rewind(
    val playerControlActions: PlayerControlActions,
    val duration: Duration = 10.seconds
) : PlayableAction {
    override val label: String = "Rewind ${duration.inWholeSeconds}s"

    override suspend fun execute() {
        playerControlActions.onRewindBy(duration)
    }
}

class FastForward(
    val playerControlActions: PlayerControlActions,
    val duration: Duration = 10.seconds
) : PlayableAction {
    override val label: String = "Fast forward ${duration.inWholeSeconds}s"

    override suspend fun execute() {
        playerControlActions.onAdvanceBy(duration)
    }
}

class NextChapter(
    val playerControlActions: PlayerControlActions
) : PlayableAction {
    override val label: String = "Next Chapter"

    override suspend fun execute() {
        playerControlActions.onNext()
    }
}

class PreviousChapter(
    val playerControlActions: PlayerControlActions
) : PlayableAction {
    override val label: String = "Previous Chapter"

    override suspend fun execute() {
        playerControlActions.onPrevious()
    }
}
