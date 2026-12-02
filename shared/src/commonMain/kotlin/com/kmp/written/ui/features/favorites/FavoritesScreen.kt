package com.kmp.written.ui.features.favorites

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import com.kmp.written.ui.components.modifiers.onKeyboardScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kmp.written.domain.models.BookInfo
import com.kmp.written.ui.components.BookGridCard
import com.kmp.written.ui.components.models.DevicePreviews
import com.kmp.written.ui.components.Empty
import com.kmp.written.ui.components.models.PreviewUtil
import com.kmp.written.ui.components.modifiers.fadingEdges
import com.kmp.written.ui.features.home.HomeViewModel
import com.kmp.written.ui.theme.AppTheme
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun FavoritesScreen(
    onBookClick: (BookInfo) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val favoriteBooks = uiState.books.filter { it.isFavorite }

    when {
        favoriteBooks.isEmpty() -> {
            Empty(
                message = "No favorite books yet.\nHeart books to add them here!"
            )
        }
        else -> {
            FavoritesScreenContent(
                favoriteBooks = favoriteBooks,
                onBookClick = onBookClick,
                modifier = modifier
            )
        }
    }
}

@Composable
fun FavoritesScreenContent(
    favoriteBooks: List<BookInfo>,
    onBookClick: (BookInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 16.dp)
        ) {
            Text(
                text = "Favorites",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            val lazyGridState = rememberLazyGridState()
            LazyVerticalGrid(
                state = lazyGridState,
                columns = GridCells.Adaptive(160.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .fadingEdges(lazyGridState, Orientation.Vertical)
                    .onKeyboardScroll(lazyGridState, Orientation.Vertical)
            ) {
                items(favoriteBooks) { book ->
                    BookGridCard(
                        book = book,
                        onClick = { onBookClick(book) }
                    )
                }
            }
        }
    }
}

@DevicePreviews
@Composable
private fun FavoritesScreenContentPreview() {
    AppTheme {
        FavoritesScreenContent(
            favoriteBooks = PreviewUtil.sampleBooks.filter { it.isFavorite },
            onBookClick = {}
        )
    }
}
