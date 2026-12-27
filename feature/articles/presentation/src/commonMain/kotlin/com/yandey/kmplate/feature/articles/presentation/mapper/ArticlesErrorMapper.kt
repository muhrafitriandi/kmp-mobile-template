package com.yandey.kmplate.feature.articles.presentation.mapper

import com.yandey.kmplate.core.platform.ExternalActionError
import com.yandey.kmplate.core.presentation.error.toMessage
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.feature.articles.domain.model.ArticlesError
import com.yandey.kmplate.feature.articles.presentation.generated.resources.Res
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_detail_file_gone
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_detail_link_unsupported
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_detail_no_app
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_error_not_found

internal fun ArticlesError.toMessage(): UiText = when (this) {
    ArticlesError.NotFound -> UiText.Resource(Res.string.articles_error_not_found)
    is ArticlesError.Data -> error.toMessage()
}

/** Why an article couldn't be opened on its site or shared. */
internal fun ExternalActionError.toMessage(): UiText = when (this) {
    ExternalActionError.UnsupportedUrl -> UiText.Resource(Res.string.articles_detail_link_unsupported)
    ExternalActionError.FileGone -> UiText.Resource(Res.string.articles_detail_file_gone)
    ExternalActionError.NoHandler -> UiText.Resource(Res.string.articles_detail_no_app)
}