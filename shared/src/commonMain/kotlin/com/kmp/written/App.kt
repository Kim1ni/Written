package com.kmp.written

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.kmp.written.domain.models.ChapterInfo
import com.kmp.written.ui.components.AppBottomNavigationBar
import com.kmp.written.ui.components.AppNavDestination
import com.kmp.written.ui.components.AppNavigationRail
import com.kmp.written.ui.components.BottomPlayerBar
import com.kmp.written.ui.features.book_details.BookDetailsScreen
import com.kmp.written.ui.features.book_details.BookDetailsViewModel
import com.kmp.written.ui.features.collections.CollectionsScreen
import com.kmp.written.ui.features.favorites.FavoritesScreen
import com.kmp.written.ui.features.home.HomeScreen
import com.kmp.written.ui.features.home.HomeViewModel
import com.kmp.written.ui.features.player.PlayerScreen
import com.kmp.written.ui.features.player.PlayerViewModel
import com.kmp.written.ui.features.search.SearchScreen
import com.kmp.written.ui.features.search.SearchViewModel
import com.kmp.written.ui.navigation.BookDetails
import com.kmp.written.ui.navigation.Collections
import com.kmp.written.ui.navigation.Favorites
import com.kmp.written.ui.navigation.Home
import com.kmp.written.ui.navigation.Player
import com.kmp.written.ui.navigation.Search
import com.kmp.written.ui.navigation.rememberAppState
import com.kmp.written.ui.theme.AppTheme
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Duration

@Composable
@Preview
fun App() {
    AppTheme {
        val appState = rememberAppState()
        val backStack = appState.backStack

        val homeViewModel: HomeViewModel = koinViewModel()
        val searchViewModel: SearchViewModel = koinViewModel()
        val bookDetailsViewModel: BookDetailsViewModel = koinViewModel()
        val playerViewModel: PlayerViewModel = koinViewModel()

        val homeBooks by homeViewModel.books.collectAsState()
        val tags by homeViewModel.tags.collectAsState()
        val selectedTag by homeViewModel.selectedTag.collectAsState()
        val recentBook by homeViewModel.recentBook.collectAsState()
        val isImporting by homeViewModel.isImporting.collectAsState()

        val searchQuery by searchViewModel.searchQuery.collectAsState()
        val selectedFilter by searchViewModel.selectedFilter.collectAsState()
        val searchResults by searchViewModel.searchResults.collectAsState()
        val authors by searchViewModel.authors.collectAsState()

        val selectedBookDetails by bookDetailsViewModel.book.collectAsState()
        val chapters by bookDetailsViewModel.chapters.collectAsState()

        val playerState by playerViewModel.playerState.collectAsState()

        val isMainTab = appState.currentDestinationIsTopLevel
        val currentDestination = when (appState.currentDestination) {
            is Home -> AppNavDestination.HOME
            is Search -> AppNavDestination.SEARCH
            is Collections -> AppNavDestination.COLLECTIONS
            is Favorites -> AppNavDestination.FAVORITES
            is BookDetails -> AppNavDestination.HOME
            is Player -> AppNavDestination.HOME
        }

        val entryProvider = entryProvider {
            entry<Home> {
                HomeScreen(
                    books = homeBooks,
                    tags = tags,
                    selectedTag = selectedTag,
                    recentBook = recentBook,
                    isImporting = isImporting,
                    onTagSelect = { tag -> homeViewModel.selectTag(tag) },
                    onBookClick = { book ->
                        bookDetailsViewModel.loadBook(book.id)
                        appState.navigateTo(BookDetails(book.id))
                    },
                    onImportFile = { file -> homeViewModel.importBook(file) }
                )
            }

            entry<Search> {
                SearchScreen(
                    searchQuery = searchQuery,
                    selectedFilter = selectedFilter,
                    searchResults = searchResults,
                    authors = authors,
                    tags = tags,
                    onQueryChange = { searchViewModel.onQueryChange(it) },
                    onFilterSelect = { searchViewModel.onFilterSelect(it) },
                    onBookClick = { book ->
                        bookDetailsViewModel.loadBook(book.id)
                        appState.navigateTo(BookDetails(book.id))
                    }
                )
            }

            entry<Collections> {
                CollectionsScreen(
                    books = homeBooks,
                    onCreateCollectionClick = {},
                    onBookClick = { book ->
                        bookDetailsViewModel.loadBook(book.id)
                        appState.navigateTo(BookDetails(book.id))
                    }
                )
            }

            entry<Favorites> {
                FavoritesScreen(
                    favoriteBooks = homeBooks.filter { it.isFavorite },
                    onBookClick = { book ->
                        bookDetailsViewModel.loadBook(book.id)
                        appState.navigateTo(BookDetails(book.id))
                    }
                )
            }

            entry<BookDetails> {
                val book = selectedBookDetails
                BookDetailsScreen(
                    book = book,
                    chapters = chapters,
                    onBackClick = { appState.navigateBack() },
                    onPlayClick = {
                        if (book != null) {
                            playerViewModel.playBook(book, chapters)
                            appState.navigateTo(Player(book.id, chapters.firstOrNull()?.id))
                        }
                    },
                    onChapterClick = { chapter ->
                        if (book != null) {
                            playerViewModel.playChapter(book, chapter)
                            appState.navigateTo(Player(book.id, chapter.id))
                        }
                    },
                    onFavoriteToggle = { bookDetailsViewModel.toggleFavorite() },
                    onBookmarkToggle = { chapterId ->
                        bookDetailsViewModel.toggleBookmark(chapterId)
                    }
                )
            }

            entry<Player> { route ->
                val activePlayerChapter = playerState.currentChapter
                val book = if (activePlayerChapter != null) {
                    homeBooks.find { it.id == activePlayerChapter.bookId } ?: selectedBookDetails
                } else selectedBookDetails

                val currentChapter = if (activePlayerChapter != null) {
                    chapters.find { it.id == activePlayerChapter.uid } ?: ChapterInfo(
                        id = activePlayerChapter.uid,
                        bookInfoId = activePlayerChapter.bookId,
                        sourceStartPage = 0,
                        sourceEndPage = 0,
                        depth = 0,
                        index = activePlayerChapter.index,
                        title = activePlayerChapter.title,
                        summary = activePlayerChapter.summary,
                        content = "",
                        lastPlayedSentenceIndex = 0,
                        playedDuration = activePlayerChapter.playedDuration,
                        totalDuration = activePlayerChapter.duration ?: Duration.ZERO,
                        isBookmarked = false
                    )
                } else {
                    chapters.find { it.id == route.chapterId } ?: chapters.firstOrNull()
                }

                val progressFraction = if (playerState.totalDuration > Duration.ZERO) {
                    (playerState.timeElapsed / playerState.totalDuration).toFloat().coerceIn(0f, 1f)
                } else 0f

                val voices by playerViewModel.voices.collectAsState()

                PlayerScreen(
                    book = book,
                    chapter = currentChapter,
                    isPlaying = playerState.isPlaying,
                    isSeeking = playerState.isSeeking,
                    progressFraction = progressFraction,
                    timeElapsed = playerState.timeElapsed,
                    totalDuration = playerState.totalDuration,
                    selectedVoice = playerState.playbackVoice,
                    voices = voices,
                    sentences = playerState.sentences,
                    currentSentenceIndex = playerState.currentSentenceIndex,
                    currentChapterIndex = playerState.currentChapterIndex,
                    totalChaptersCount = playerState.totalChaptersInBook,
                    queue = playerState.queue,
                    playbackSpeed = playerState.playbackSpeed,
                    onSeek = { fraction -> playerViewModel.seekToFraction(fraction) },
                    onSentenceClick = { sentenceIdx -> playerViewModel.seekToSentence(sentenceIdx) },
                    onSpeedClick = { playerViewModel.toggleSpeed() },
                    onPlayPauseClick = { playerViewModel.togglePlayPause() },
                    onRewindClick = { playerViewModel.rewind10s() },
                    onForwardClick = { playerViewModel.forward10s() },
                    onPreviousChapterClick = { playerViewModel.previousChapter() },
                    onNextChapterClick = { playerViewModel.nextChapter() },
                    onChapterSelect = { selectedChapter -> playerViewModel.chapterPlayer.play(selectedChapter) },
                    onBookmarkToggle = {
                        currentChapter?.let { chapter ->
                            playerViewModel.toggleBookmark(chapter.id)
                        }
                    },
                    onVoiceSelect = { voice -> playerViewModel.selectVoice(voice) },
                    onVoiceDownload = { voice -> playerViewModel.downloadVoice(voice) },
                    onCancelVoiceDownload = { voice -> playerViewModel.cancelVoiceDownload(voice) },
                    onBackClick = { appState.navigateBack() }
                )
            }
        }

        Row(modifier = Modifier.fillMaxSize()) {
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
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.weight(1f).padding(it)) {
                    Box(modifier = Modifier.weight(1f)) {
                        NavDisplay(
                            backStack = backStack,
                            entryProvider = entryProvider,
                            onBack = appState::navigateBack
                        )
                    }

                    val playingChapter = playerState.currentChapter
                    val displayBook = recentBook
                    if (appState.canShowMiniPlayerBar && (playingChapter != null || displayBook != null)) {
                        val activeBook = if (playingChapter != null) {
                            homeBooks.find { it.id == playingChapter.bookId } ?: displayBook
                        } else displayBook

                        if (activeBook != null) {
                            BottomPlayerBar(
                                book = activeBook,
                                chapterTitle = playingChapter?.title ?: "Chapter 1",
                                isPlaying = playerState.isPlaying,
                                isSeeking = playerState.isSeeking,
                                onPlayPauseClick = { playerViewModel.togglePlayPause() },
                                onRewindClick = { playerViewModel.rewind10s() },
                                onBarClick = {
                                    bookDetailsViewModel.loadBook(activeBook.id)
                                    appState.navigateTo(Player(activeBook.id, playingChapter?.uid))
                                }
                            )
                        }
                    }

                    if (!appState.isShowingRail && isMainTab) {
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
