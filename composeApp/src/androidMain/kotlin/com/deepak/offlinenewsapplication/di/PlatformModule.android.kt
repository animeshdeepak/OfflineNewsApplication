package com.deepak.offlinenewsapplication.di

import androidx.room.Room
import com.deepak.offlinenewsapplication.data.local.AppDatabase
import com.deepak.offlinenewsapplication.data.local.getRoomDatabase
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun platformModule(): Module = module {
    single<HttpClientEngine> { OkHttp.create() }
    single<AppDatabase> {
        val context = androidContext()
        val dbFile = context.getDatabasePath("articles.db")
        getRoomDatabase(Room.databaseBuilder<AppDatabase>(context, dbFile.absolutePath))
    }
}
