package com.deepak.offlinenewsapplication.di

import com.deepak.offlinenewsapplication.ui.feed.FeedViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val feedModule = module {
    viewModel { FeedViewModel(get()) }
}
