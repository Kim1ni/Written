package com.kmp.written.di

import com.kmp.written.ui.features.book_details.BookDetailsViewModel
import com.kmp.written.ui.features.collections.CollectionDetailsViewModel
import com.kmp.written.ui.features.collections.CollectionsViewModel
import com.kmp.written.ui.features.home.HomeViewModel
import com.kmp.written.ui.features.player.PlayerViewModel
import com.kmp.written.ui.features.search.SearchViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val uiModule = module {
    viewModelOf(::HomeViewModel)
    viewModelOf(::SearchViewModel)
    viewModelOf(::BookDetailsViewModel)
    viewModelOf(::PlayerViewModel)
    viewModelOf(::CollectionsViewModel)
    viewModelOf(::CollectionDetailsViewModel)
}