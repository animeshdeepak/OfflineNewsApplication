package com.deepak.offlinenewsapplication.di

import com.deepak.offlinenewsapplication.data.local.AppDatabase
import org.koin.dsl.module

val daoModule = module {
    single { get<AppDatabase>().articleDao() }
}
