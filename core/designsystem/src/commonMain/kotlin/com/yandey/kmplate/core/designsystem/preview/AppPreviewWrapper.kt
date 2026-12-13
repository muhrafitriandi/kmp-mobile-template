package com.yandey.kmplate.core.designsystem.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewWrapperProvider
import com.yandey.kmplate.core.designsystem.theme.AppTheme

/**
 * The one wrapper of every preview (kmp-compose-components, "Previews"): `@PreviewWrapper(AppPreviewWrapper::class)` on a
 * `@Preview` function renders it in [AppTheme] with the spec colors (no dynamic color), so previews look the same on every
 * machine and never repeat the theme call.
 */
public class AppPreviewWrapper : PreviewWrapperProvider {
    /** Wraps [content] in [AppTheme], with dynamic color off so previews show the spec's colors. */
    @Composable
    override fun Wrap(content: @Composable () -> Unit): Unit = AppTheme(dynamicColor = false, content = content)
}