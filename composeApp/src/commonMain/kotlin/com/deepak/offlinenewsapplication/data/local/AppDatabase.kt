package com.deepak.offlinenewsapplication.data.local

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor

@Database(entities = [ArticleEntity::class], version = 1, exportSchema = false)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun articleDao(): ArticleDao
}

// Room's KSP processor auto-generates the `actual` implementation for each target at compile time.
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase>
