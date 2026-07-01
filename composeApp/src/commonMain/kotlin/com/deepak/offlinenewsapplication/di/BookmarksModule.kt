package com.deepak.offlinenewsapplication.di

import com.deepak.offlinenewsapplication.ui.bookmarks.BookmarksViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val bookmarksModule = module {
    viewModel { BookmarksViewModel(get()) }
}
