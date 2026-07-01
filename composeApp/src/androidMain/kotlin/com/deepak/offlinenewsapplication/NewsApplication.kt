package com.deepak.offlinenewsapplication

import android.app.Application
import com.deepak.offlinenewsapplication.di.initKoin
import org.koin.android.ext.koin.androidContext

class NewsApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin {
            androidContext(this@NewsApplication)
        }
    }
}
