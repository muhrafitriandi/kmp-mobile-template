package com.yandey.kmplate.core.designsystem.preview

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewWrapperProvider
import com.yandey.kmplate.core.designsystem.theme.AppTheme

/**
 * The one wrapper of every preview (kmp-compose-components, "Previews"): `@PreviewWrapper(AppPreviewWrapper::class)` on a
 * `@Preview` function renders it in [AppTheme] with the spec colors (no dynamic color) on the theme's background, so previews
 * look the same on every machine, their text is readable on the editor's own background, and none repeats the theme call.
 */
class AppPreviewWrapper : PreviewWrapperProvider {
    /** Wraps [content] in [AppTheme], with dynamic color off so previews show the spec's colors, on a [Surface] like a screen's. */
    @Composable
    override fun Wrap(content: @Composable () -> Unit): Unit = AppTheme(dynamicColor = false) { Surface(content = content) }
}