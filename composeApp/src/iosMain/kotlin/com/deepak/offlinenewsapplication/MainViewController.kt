package com.deepak.offlinenewsapplication

import androidx.compose.ui.window.ComposeUIViewController
import coil3.PlatformContext
import coil3.SingletonImageLoader
import com.deepak.offlinenewsapplication.di.initKoin
import com.deepak.offlinenewsapplication.image.createImageLoader
import org.koin.core.error.KoinApplicationAlreadyStartedException
import platform.UIKit.UIViewController

fun MainViewController(): UIViewController {
    try {
        initKoin()
    } catch (e: KoinApplicationAlreadyStartedException) {
        // Koin already started (e.g. re-entrant call from an Xcode preview) — safe to ignore.
    }
    SingletonImageLoader.setSafe { createImageLoader(PlatformContext.INSTANCE) }
    return ComposeUIViewController { App() }
}
