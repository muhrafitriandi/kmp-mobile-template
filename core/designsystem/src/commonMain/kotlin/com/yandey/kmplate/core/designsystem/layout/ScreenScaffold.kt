package com.yandey.kmplate.core.designsystem.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Every screen's frame, so the system bars look the same everywhere. [topBar] (a `TopBar`, which pads itself below the
 * status bar) sits on top; the content starts below it, clear of the sides' cutouts, and shrinks above the keyboard.
 *
 * At the bottom each platform keeps its own look. On Android the content ends above the navigation bar, which shows the
 * theme's background. On iPhone it reaches the bottom of the screen, behind the home indicator. [content] gets the area it has to
 * keep clear as `contentPadding`: a list or a scrolling column puts it inside its scroll (`LazyColumn(contentPadding = …)`,
 * `Modifier.verticalScroll(…).padding(contentPadding)`), so its last item still ends above it. Content that doesn't scroll pads by it.
 * [floatingButton] (a `FloatingButton`) floats at the bottom end, above the navigation bar, home indicator and keyboard.
 */
@Composable
fun ScreenScaffold(
    topBar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    floatingButton: @Composable () -> Unit = {},
    content: @Composable (contentPadding: PaddingValues) -> Unit,
) {
    // The content ends above these, so they are not part of what it has to keep clear itself.
    val endsAbove = solidNavigationBar.union(WindowInsets.ime)
    // No content insets from Scaffold: the top bar pads itself, and the rest is handled once, here.
    Scaffold(
        modifier = modifier,
        topBar = topBar,
        floatingActionButton = { Box(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.End))) { floatingButton() } },
        contentWindowInsets = WindowInsets(0),
    ) { topBarPadding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(topBarPadding)
                .consumeWindowInsets(topBarPadding)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .windowInsetsPadding(endsAbove),
        ) {
            // What is left: the home indicator, or nothing. `asPaddingValues` knows nothing of the padding above, hence `exclude`.
            content(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).exclude(endsAbove).asPaddingValues())
        }
    }
}