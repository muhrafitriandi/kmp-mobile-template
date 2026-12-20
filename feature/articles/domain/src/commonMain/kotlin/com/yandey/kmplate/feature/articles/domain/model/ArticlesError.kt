package com.yandey.kmplate.feature.articles.domain.model

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Error

/** What can go wrong in the articles feature. The public API has no business error codes: a missing article and technical failures. */
sealed interface ArticlesError : Error {
    /** The server has no article with that id (deleted, or a wrong deep link). */
    data object NotFound : ArticlesError

    data class Data(val error: DataError) : ArticlesError
}