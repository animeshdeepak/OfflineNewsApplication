package com.deepak.offlinenewsapplication.di

import com.deepak.offlinenewsapplication.ui.search.SearchViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val searchModule = module {
    viewModel { SearchViewModel(get()) }
}
