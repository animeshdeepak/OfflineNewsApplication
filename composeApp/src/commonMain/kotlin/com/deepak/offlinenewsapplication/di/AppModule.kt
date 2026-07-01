package com.deepak.offlinenewsapplication.di

import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.KoinAppDeclaration

expect fun platformModule(): Module

fun appModules(): List<Module> = listOf(
    platformModule(),
    networkModule,
    daoModule,
    repositoryModule,
    feedModule,
    searchModule,
    bookmarksModule,
    articleDetailModule,
)

fun initKoin(config: KoinAppDeclaration? = null) {
    startKoin {
        config?.invoke(this)
        modules(appModules())
    }
}
