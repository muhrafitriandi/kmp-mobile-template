package com.yandey.kmplate

import androidx.compose.ui.window.ComposeUIViewController

// PascalCase on purpose: Swift calls it like a type (`MainViewControllerKt.MainViewController()`).
@Suppress("FunctionNaming", "ktlint:standard:function-naming")
fun MainViewController() = ComposeUIViewController { App() }