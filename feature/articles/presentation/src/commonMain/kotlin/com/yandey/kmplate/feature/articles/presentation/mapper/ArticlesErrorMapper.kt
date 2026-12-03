package com.yandey.kmplate.feature.articles.presentation.mapper

import com.yandey.kmplate.core.presentation.error.toMessage
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.feature.articles.domain.model.ArticlesError

internal fun ArticlesError.toMessage(): UiText = when (this) {
    is ArticlesError.Data -> error.toMessage()
}