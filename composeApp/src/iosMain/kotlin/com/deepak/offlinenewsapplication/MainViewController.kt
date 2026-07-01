package com.deepak.offlinenewsapplication

import androidx.compose.ui.window.ComposeUIViewController
import com.deepak.offlinenewsapplication.di.initKoin
import org.koin.core.error.KoinApplicationAlreadyStartedException
import platform.UIKit.UIViewController

fun MainViewController(): UIViewController {
    try {
        initKoin()
    } catch (e: KoinApplicationAlreadyStartedException) {
        // Koin already started (e.g. re-entrant call from an Xcode preview) — safe to ignore.
    }
    return ComposeUIViewController { App() }
}
