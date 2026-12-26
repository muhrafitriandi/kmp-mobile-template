package com.yandey.kmplate.feature.articles.presentation

import androidx.compose.runtime.Composable
import com.yandey.kmplate.core.designsystem.format.LocaleFormat
import com.yandey.kmplate.feature.articles.presentation.generated.resources.Res
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_source_and_date
import com.yandey.kmplate.feature.articles.presentation.model.ArticleUiModel
import org.jetbrains.compose.resources.stringResource

/** "NASA · 3 Dec 2026", or only the site when the date isn't known. Written here, so it follows a change of the app's language. */
@Composable
internal fun ArticleUiModel.sourceAndDate(): String =
    if (publishedOn == null) siteName else stringResource(Res.string.articles_source_and_date, siteName, LocaleFormat.date(publishedOn))