package com.yandey.kmplate.feature.articles.presentation.detail

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.designsystem.component.EmptyState
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.layout.ScreenScaffold
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.feature.articles.presentation.generated.resources.Res
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_detail_none_body
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_detail_none_title
import org.jetbrains.compose.resources.stringResource

/** The detail pane of a wide window while no article is open (`ListDetail.list` in `articlesEntries`). */
@Composable
internal fun NoArticleSelected() {
    ScreenScaffold(topBar = {}) { contentPadding ->
        EmptyState(
            title = stringResource(Res.string.articles_detail_none_title),
            body = stringResource(Res.string.articles_detail_none_body),
            icon = AppIcons.Description,
            modifier = Modifier.fillMaxSize().padding(contentPadding).padding(Spacing.L),
        )
    }
}

@Preview(widthDp = 600, heightDp = 800)
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun NoArticleSelectedPreview() {
    NoArticleSelected()
}