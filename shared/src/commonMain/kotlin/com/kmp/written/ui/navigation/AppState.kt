package com.kmp.written.ui.navigation

import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.window.core.layout.WindowSizeClass

class AppState(
    val backStack: SnapshotStateList<AppRoute>,
    initialWindowSizeClass: WindowSizeClass
) {
    var windowSizeClass: WindowSizeClass by mutableStateOf(initialWindowSizeClass)
        private set

    val currentDestination: AppRoute
        get() = backStack.lastOrNull() ?: backStack.first()

    val currentDestinationIsTopLevel: Boolean
        get() = currentDestination is TopLevelRoute

    val canShowMiniPlayerBar: Boolean
        get() = currentDestination !is Player && currentDestination !is PlayerQueue && currentDestination !is VoiceSelection

    // Track if the user explicitly clicked to override the default behavior
    private var userExplicitlyToggled by mutableStateOf(false)
    private var manualRailState by mutableStateOf(initialWindowSizeClass.isCompact())


    var railIsExpanded: Boolean
        get() {
            // If user hasn't manually toggled, follow windowSizeClass. Otherwise, respect user choice.
            return if (!userExplicitlyToggled) windowSizeClass.isExpanded() else manualRailState
        }
        set(value) {
            userExplicitlyToggled = true
            manualRailState = value
        }

    var isShowingRail: Boolean
        get() = windowSizeClass.isMedium() || windowSizeClass.isExpanded()
        set(value) {
            if (value) expandRail() else collapseRail()
        }

    fun updateWindowSizeClass(newSizeClass: WindowSizeClass) {
        if (windowSizeClass != newSizeClass) {
            windowSizeClass = newSizeClass
            userExplicitlyToggled = false
        }
    }

    fun navigateToTopLevel(route: TopLevelRoute) {
        backStack.clear()
        navigateTo(route)
    }

    fun navigateTo(route: AppRoute) {
        backStack.add(route)
    }

    fun navigateBack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    fun toggleRailExpanded() {
        if (railIsExpanded) {
            collapseRail()
        } else {
            expandRail()
        }
    }

    fun expandRail() {
        railIsExpanded = true
    }

    fun collapseRail() {
        railIsExpanded = false
    }
}

@Composable
fun rememberAppState(
    initialRoute: AppRoute = Home
): AppState {
    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    val backStack = remember { mutableStateListOf(initialRoute) }

    val appState = remember(windowSizeClass) {
        AppState(backStack, windowSizeClass)
    }

    // Keep windowSizeClass updated if it changes higher up
    appState.updateWindowSizeClass(windowSizeClass)

    return appState
}