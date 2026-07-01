package com.deepak.offlinenewsapplication.di

import com.deepak.offlinenewsapplication.data.remote.NewsApiService
import com.deepak.offlinenewsapplication.data.remote.NewsApiServiceImpl
import com.deepak.offlinenewsapplication.data.remote.createHttpClient
import kotlinx.serialization.json.Json
import org.koin.dsl.module

val networkModule = module {
    single {
        Json {
            ignoreUnknownKeys = true
            isLenient = true
            explicitNulls = false
        }
    }
    single { createHttpClient(engine = get(), json = get()) }
    single<NewsApiService> { NewsApiServiceImpl(httpClient = get()) }
}
