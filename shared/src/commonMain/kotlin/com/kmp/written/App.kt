package com.kmp.written

import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.metadata
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import com.kmp.written.ui.navigation.AppBottomNavigationBar
import com.kmp.written.ui.navigation.AppNavDestination
import com.kmp.written.ui.navigation.AppNavigationRail
import com.kmp.written.ui.features.book_details.BookDetailsScreen
import com.kmp.written.ui.features.collections.CollectionDetailsScreen
import com.kmp.written.ui.features.collections.CollectionsScreen
import com.kmp.written.ui.features.favorites.FavoritesScreen
import com.kmp.written.ui.features.home.HomeScreen
import com.kmp.written.ui.features.player.PlayerQueueScreen
import com.kmp.written.ui.features.player.PlayerScreen
import com.kmp.written.ui.features.player.PlayerViewModel
import com.kmp.written.ui.features.player.VoiceSelectionScreen
import com.kmp.written.ui.features.search.SearchScreen
import com.kmp.written.ui.navigation.AppRoute
import com.kmp.written.ui.navigation.BookDetails
import com.kmp.written.ui.navigation.CollectionDetails
import com.kmp.written.ui.navigation.Collections
import com.kmp.written.ui.navigation.Favorites
import com.kmp.written.ui.navigation.Home
import com.kmp.written.ui.navigation.Player
import com.kmp.written.ui.navigation.PlayerQueue
import com.kmp.written.ui.navigation.Search
import com.kmp.written.ui.navigation.VoiceSelection
import com.kmp.written.ui.navigation.mainPaneMetaData
import com.kmp.written.ui.navigation.rememberAdaptiveSupportingPaneOverlayStrategy
import com.kmp.written.ui.navigation.rememberAppState
import com.kmp.written.ui.navigation.supportingPaneMetaData
import com.kmp.written.ui.components.modifiers.onKeyboardNavigation
import com.kmp.written.ui.navigation.defaultBackTransition
import com.kmp.written.ui.navigation.defaultForwardTransition
import com.kmp.written.ui.navigation.defaultPredictiveBackTransition
import com.kmp.written.ui.navigation.motion
import com.kmp.written.ui.navigation.slideDown
import com.kmp.written.ui.navigation.slideUp
import com.kmp.written.ui.theme.AppTheme
import org.koin.compose.viewmodel.koinViewModel

@Composable
@Preview
fun App(
    openPlayerOnStart: Boolean = false,
    onPlayerOpened: () -> Unit = {}
) {
    AppTheme {
        val appState = rememberAppState()
        val backStack = appState.backStack

        val playerViewModel: PlayerViewModel = koinViewModel()
        val playerUiState by playerViewModel.uiState.collectAsState()
        val playingChapter = playerUiState.playerState.currentChapter

        val rootFocusRequester = remember { FocusRequester() }

        LaunchedEffect(Unit) {
            try {
                rootFocusRequester.requestFocus()
            } catch (_: Exception) {}
        }

        LaunchedEffect(openPlayerOnStart, playingChapter) {
            if (openPlayerOnStart && playingChapter != null) {
                appState.navigateTo(Player(playingChapter.bookId, playingChapter.uid))
                onPlayerOpened()
            }
        }

        val isMainTab = appState.currentDestinationIsTopLevel
        val currentDestination = when (appState.currentDestination) {
            is Home -> AppNavDestination.HOME
            is Search -> AppNavDestination.SEARCH
            is Collections -> AppNavDestination.COLLECTIONS
            is Favorites -> AppNavDestination.FAVORITES
            is BookDetails -> AppNavDestination.HOME
            is CollectionDetails -> AppNavDestination.COLLECTIONS
            is Player -> AppNavDestination.HOME
            is PlayerQueue -> AppNavDestination.HOME
            is VoiceSelection -> AppNavDestination.HOME
        }

        val supportingPaneStrategy = rememberAdaptiveSupportingPaneOverlayStrategy<AppRoute>()

        val motionScheme = MaterialTheme.motionScheme

        Row(
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(rootFocusRequester)
                .onKeyboardNavigation(appState)
        ) {
            if (appState.isShowingRail) {
                AppNavigationRail(
                    currentDestination = currentDestination,
                    railIsExpanded = appState.railIsExpanded,
                    onToggleRailExpanded = { appState.toggleRailExpanded() },
                    onNavigateTo = { destination ->
                        appState.navigateToTopLevel(destination.route)
                    }
                )
            }

            Scaffold(
                contentColor = MaterialTheme.colorScheme.onSurface,
                containerColor = MaterialTheme.colorScheme.surface,
                contentWindowInsets = WindowInsets(0, 0, 0, 0)
            ) { padding ->
                Column(modifier = Modifier.weight(1f).padding(padding)) {
                    Box(modifier = Modifier.weight(1f)) {
                        SharedTransitionLayout {
                            val entryProvider = entryProvider {
                                entry<Home> {
                                    HomeScreen(
                                        onBookClick = { book ->
                                            appState.navigateTo(BookDetails(book.id))
                                        },
                                    )
                                }

                                entry<Search> {
                                    SearchScreen(
                                        onBookClick = { book ->
                                            appState.navigateTo(BookDetails(book.id))
                                        }
                                    )
                                }

                                entry<Collections> {
                                    CollectionsScreen(
                                        onBookClick = { book ->
                                            appState.navigateTo(BookDetails(book.id))
                                        },
                                        onCollectionClick = { collection ->
                                            appState.navigateTo(CollectionDetails(collection.id))
                                        }
                                    )
                                }

                                entry<Favorites> {
                                    FavoritesScreen(
                                        onBookClick = { book ->
                                            appState.navigateTo(BookDetails(book.id))
                                        }
                                    )
                                }

                                entry<BookDetails> { route ->
                                    BookDetailsScreen(
                                        bookId = route.bookId,
                                        onBackClick = { appState.navigateBack() },
                                        onNavigateToPlayer = { bookId, chapterId ->
                                            appState.navigateTo(Player(bookId, chapterId))
                                        },
                                    )
                                }

                                entry<CollectionDetails> { route ->
                                    CollectionDetailsScreen(
                                        collectionId = route.collectionId,
                                        onBackClick = { appState.navigateBack() },
                                        onBookClick = { book ->
                                            appState.navigateTo(BookDetails(book.id))
                                        },
                                        onNavigateToPlayer = { bookId, chapterId ->
                                            appState.navigateTo(Player(bookId, chapterId))
                                        }
                                    )
                                }

                                entry<Player>(
                                    metadata = metadata {
                                        mainPaneMetaData()
                                        motion(
                                            forward = { slideUp(motionScheme) },
                                            back = { slideDown(motionScheme) }
                                        )
                                    }
                                ) { route ->
                                    PlayerScreen(
                                        onOpenQueueClick = { appState.navigateTo(PlayerQueue(route.bookId)) },
                                        onOpenVoiceClick = { appState.navigateTo(VoiceSelection(route.bookId)) },
                                        onCoverClick = { appState.navigateTo(BookDetails(route.bookId)) },
                                        onBackClick = { appState.navigateBack() }
                                    )
                                }

                                entry<PlayerQueue>(metadata = supportingPaneMetaData()) {
                                    PlayerQueueScreen(
                                        onCloseClick = { appState.navigateBack() }
                                    )
                                }

                                entry<VoiceSelection>(metadata = supportingPaneMetaData()) {
                                    VoiceSelectionScreen(
                                        onCloseClick = { appState.navigateBack() }
                                    )
                                }
                            }

                            NavDisplay(
                                backStack = backStack,
                                transitionSpec = defaultForwardTransition(),
                                popTransitionSpec = defaultBackTransition(),
                                predictivePopTransitionSpec = defaultPredictiveBackTransition(),
                                entryProvider = entryProvider,
                                sceneStrategies = listOf(supportingPaneStrategy),
                                onBack = appState::navigateBack
                            )
                        }
                    }

                    val playingChapter = playerUiState.playerState.currentChapter
                    val isShowingBottomNav = !appState.isShowingRail && isMainTab

                    if (appState.canShowMiniPlayerBar && playingChapter != null) {
                        BottomPlayerBar(
                            chapter = playingChapter,
                            isPlaying = playerUiState.isPlaying,
                            isSeeking = playerUiState.isSeeking,
                            onPlayPauseClick = { playerViewModel.togglePlayPause() },
                            onRewindClick = { playerViewModel.rewind10s() },
                            onBarClick = {
                                appState.navigateTo(Player(playingChapter.bookId, playingChapter.uid))
                            },
                            onCoverClick = {
                                appState.navigateTo(BookDetails(playingChapter.bookId))
                            },
                            windowInsets = if (!isShowingBottomNav) {
                                WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)
                            } else {
                                WindowInsets(0)
                            }
                        )
                    }

                    if (isShowingBottomNav) {
                        AppBottomNavigationBar(
                            currentDestination = currentDestination,
                            onNavigateTo = { destination ->
                                appState.navigateToTopLevel(destination.route)
                            }
                        )
                    }
                }
            }
        }
    }
}