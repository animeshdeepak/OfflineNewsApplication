package com.deepak.offlinenewsapplication.di

import com.deepak.offlinenewsapplication.data.repository.NewsRepository
import com.deepak.offlinenewsapplication.data.repository.NewsRepositoryImpl
import org.koin.dsl.module

val repositoryModule = module {
    single<NewsRepository> { NewsRepositoryImpl(api = get(), dao = get()) }
}
