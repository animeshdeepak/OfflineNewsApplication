package com.deepak.offlinenewsapplication.di

import org.koin.core.module.Module
import org.koin.dsl.module

actual fun platformModule(): Module = module {
    // TODO: bind HttpClientEngine (Darwin.create()) and AppDatabase (Room.databaseBuilder with NSFileManager-based path)
}
