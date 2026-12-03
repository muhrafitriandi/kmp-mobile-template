package com.yandey.kmplate.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.yandey.kmplate.composeapp.generated.resources.Res
import com.yandey.kmplate.composeapp.generated.resources.app_home_title
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

/** Placeholder start screen until the articles feature replaces it (roadmap Phase 9). */
@Composable
internal fun HomeScreen(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .safeContentPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = stringResource(Res.string.app_home_title), style = MaterialTheme.typography.headlineMedium)
    }
}

@Preview
@Composable
private fun HomeScreenPreview() = AppTheme(dynamicColor = false) { HomeScreen() }