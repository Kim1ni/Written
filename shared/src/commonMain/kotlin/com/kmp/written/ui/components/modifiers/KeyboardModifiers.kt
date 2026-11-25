package com.kmp.written.ui.components.modifiers

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import com.kmp.written.ui.components.models.FastForward
import com.kmp.written.ui.components.models.NavigateBack
import com.kmp.written.ui.components.models.NavigateToCollections
import com.kmp.written.ui.components.models.NavigateToFavorites
import com.kmp.written.ui.components.models.NavigateToHome
import com.kmp.written.ui.components.models.NavigateToSearch
import com.kmp.written.ui.components.models.NextChapter
import com.kmp.written.ui.components.models.PreviousChapter
import com.kmp.written.ui.components.models.Rewind
import com.kmp.written.ui.components.models.ScrollDown
import com.kmp.written.ui.components.models.ScrollLeft
import com.kmp.written.ui.components.models.ScrollRight
import com.kmp.written.ui.components.models.ScrollUp
import com.kmp.written.ui.components.models.TogglePlayPause
import com.kmp.written.ui.features.player.PlayerControlActions
import com.kmp.written.ui.navigation.AppState
import kotlinx.coroutines.launch

@Composable
fun Modifier.onKeyboardScroll(
    scrollableState: ScrollableState,
    orientation: Orientation = Orientation.Vertical
): Modifier {
    val coroutineScope = rememberCoroutineScope()
    val scrollUp = remember(scrollableState) { ScrollUp(scrollableState) }
    val scrollDown = remember(scrollableState) { ScrollDown(scrollableState) }
    val scrollLeft = remember(scrollableState) { ScrollLeft(scrollableState) }
    val scrollRight = remember(scrollableState) { ScrollRight(scrollableState) }

    return this
        .focusable()
        .onKeyEvent { keyEvent ->
            if (keyEvent.type != KeyEventType.KeyDown) return@onKeyEvent false

            when (keyEvent.key) {
                Key.DirectionUp, Key.PageUp -> {
                    if (orientation == Orientation.Vertical) {
                        coroutineScope.launch { scrollUp.execute() }
                        true
                    } else false
                }

                Key.DirectionDown, Key.PageDown -> {
                    if (orientation == Orientation.Vertical) {
                        coroutineScope.launch { scrollDown.execute() }
                        true
                    } else false
                }

                Key.DirectionLeft -> {
                    if (orientation == Orientation.Horizontal) {
                        coroutineScope.launch { scrollLeft.execute() }
                        true
                    } else false
                }

                Key.DirectionRight -> {
                    if (orientation == Orientation.Horizontal) {
                        coroutineScope.launch { scrollRight.execute() }
                        true
                    } else false
                }

                else -> false
            }
        }
}

@Composable
fun Modifier.onKeyboardNavigation(
    appState: AppState
): Modifier {
    val coroutineScope = rememberCoroutineScope()
    val navHome = remember(appState) { NavigateToHome(appState) }
    val navSearch = remember(appState) { NavigateToSearch(appState) }
    val navCollections = remember(appState) { NavigateToCollections(appState) }
    val navFavorites = remember(appState) { NavigateToFavorites(appState) }
    val navBack = remember(appState) { NavigateBack(appState) }

    return this
        .focusable()
        .onKeyEvent { keyEvent ->
            if (keyEvent.type != KeyEventType.KeyDown) return@onKeyEvent false

            val isShortcutModifier = keyEvent.isCtrlPressed || keyEvent.isMetaPressed || keyEvent.isAltPressed

            when {
                isShortcutModifier && keyEvent.key == Key.One -> {
                    coroutineScope.launch { navHome.execute() }
                    true
                }
                isShortcutModifier && keyEvent.key == Key.Two -> {
                    coroutineScope.launch { navSearch.execute() }
                    true
                }
                isShortcutModifier && keyEvent.key == Key.Three -> {
                    coroutineScope.launch { navCollections.execute() }
                    true
                }
                isShortcutModifier && keyEvent.key == Key.Four -> {
                    coroutineScope.launch { navFavorites.execute() }
                    true
                }
                isShortcutModifier && (keyEvent.key == Key.DirectionLeft || keyEvent.key == Key.Backspace) -> {
                    coroutineScope.launch { navBack.execute() }
                    true
                }
                else -> false
            }
        }
}

@Composable
fun Modifier.onKeyboardPlayback(
    isPlaying: Boolean,
    playerControlActions: PlayerControlActions
): Modifier {
    val coroutineScope = rememberCoroutineScope()
    val togglePlayPause = remember(isPlaying, playerControlActions) { TogglePlayPause(isPlaying, playerControlActions) }
    val rewind = remember(playerControlActions) { Rewind(playerControlActions) }
    val fastForward = remember(playerControlActions) { FastForward(playerControlActions) }
    val nextChapter = remember(playerControlActions) { NextChapter(playerControlActions) }
    val previousChapter = remember(playerControlActions) { PreviousChapter(playerControlActions) }

    return this
        .focusable()
        .onKeyEvent { keyEvent ->
            if (keyEvent.type != KeyEventType.KeyDown) return@onKeyEvent false

            when (keyEvent.key) {
                Key.Spacebar, Key.MediaPlayPause, Key.MediaPlay, Key.MediaPause -> {
                    coroutineScope.launch { togglePlayPause.execute() }
                    true
                }
                Key.MediaRewind, Key.DirectionLeft -> {
                    coroutineScope.launch { rewind.execute() }
                    true
                }
                Key.MediaFastForward, Key.DirectionRight -> {
                    coroutineScope.launch { fastForward.execute() }
                    true
                }
                Key.MediaNext -> {
                    coroutineScope.launch { nextChapter.execute() }
                    true
                }
                Key.MediaPrevious -> {
                    coroutineScope.launch { previousChapter.execute() }
                    true
                }
                else -> false
            }
        }
}
