package com.deepak.offlinenewsapplication.di

import com.deepak.offlinenewsapplication.ui.articledetail.ArticleDetailViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val articleDetailModule = module {
    viewModel { (url: String) -> ArticleDetailViewModel(url, get()) }
}
