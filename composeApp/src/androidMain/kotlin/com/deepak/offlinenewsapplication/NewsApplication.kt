package com.deepak.offlinenewsapplication

import android.app.Application
import coil3.SingletonImageLoader
import com.deepak.offlinenewsapplication.di.initKoin
import com.deepak.offlinenewsapplication.image.createImageLoader
import org.koin.android.ext.koin.androidContext

class NewsApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin {
            androidContext(this@NewsApplication)
        }
        SingletonImageLoader.setSafe { createImageLoader(it) }
    }
}
