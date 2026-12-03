package com.yandey.kmplate.feature.articles.domain.model

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Error

/** What can go wrong in the articles feature. The public API has no business error codes, so only technical failures. */
sealed interface ArticlesError : Error {
    data class Data(val error: DataError) : ArticlesError
}