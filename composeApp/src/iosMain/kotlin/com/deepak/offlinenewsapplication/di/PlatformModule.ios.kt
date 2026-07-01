package com.deepak.offlinenewsapplication.di

import androidx.room.Room
import com.deepak.offlinenewsapplication.data.local.AppDatabase
import com.deepak.offlinenewsapplication.data.local.getRoomDatabase
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin
import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
actual fun platformModule(): Module = module {
    single<HttpClientEngine> { Darwin.create() }
    single<AppDatabase> {
        val documentsDir = NSFileManager.defaultManager.URLForDirectory(
            directory = NSDocumentDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = true,
            error = null,
        )
        val dbFilePath = requireNotNull(documentsDir?.path) { "Could not resolve documents directory" } +
            "/articles.db"
        getRoomDatabase(Room.databaseBuilder<AppDatabase>(name = dbFilePath))
    }
}
