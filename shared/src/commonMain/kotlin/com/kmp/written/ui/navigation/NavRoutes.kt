package com.kmp.written.ui.navigation

import androidx.navigation3.runtime.NavKey
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.ChapterInfoId
import com.kmp.written.domain.models.CollectionInfoId
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute : NavKey

@Serializable
sealed interface TopLevelRoute : AppRoute

@Serializable
sealed interface MiniAppRoute : AppRoute

@Serializable
data object Home : AppRoute, TopLevelRoute

@Serializable
data object Search : AppRoute, TopLevelRoute

@Serializable
data object Collections : AppRoute, TopLevelRoute

@Serializable
data object Favorites : AppRoute, TopLevelRoute

@Serializable
data class BookDetails(val bookId: BookInfoId) : AppRoute

@Serializable
data class CollectionDetails(val collectionId: CollectionInfoId) : AppRoute

@Serializable
data class Player(val bookId: BookInfoId, val chapterId: ChapterInfoId?) : AppRoute

@Serializable
data class PlayerQueue(val bookId: BookInfoId) : AppRoute, MiniAppRoute

@Serializable
data class VoiceSelection(val bookId: BookInfoId) : AppRoute, MiniAppRoute
