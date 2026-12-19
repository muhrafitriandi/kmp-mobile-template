package com.yandey.kmplate

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.uikit.LocalUIViewController
import androidx.compose.ui.window.ComposeUIViewController
import com.yandey.kmplate.appearance.LocalHostViewController

// PascalCase on purpose: Swift calls it like a type (`MainViewControllerKt.MainViewController()`).
@Suppress("FunctionNaming", "ktlint:standard:function-naming")
fun MainViewController() = ComposeUIViewController {
    CompositionLocalProvider(LocalHostViewController provides LocalUIViewController.current) { App() }
}