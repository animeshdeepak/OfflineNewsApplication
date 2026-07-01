package com.deepak.offlinenewsapplication.di

import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.KoinAppDeclaration

expect fun platformModule(): Module

fun appModules(): List<Module> = listOf(
    platformModule(),
    // networkModule, daoModule, repositoryModule, and per-screen viewModel modules
    // are added here once those pieces exist (Phase 2/3 of the project plan).
)

fun initKoin(config: KoinAppDeclaration? = null) {
    startKoin {
        config?.invoke(this)
        modules(appModules())
    }
}
