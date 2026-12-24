package com.yandey.kmplate.feature.publishers.domain.model

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Error

/** What can go wrong in the publishers feature (kmp-error-handling). */
sealed interface PublishersError : Error {
    data class Data(val error: DataError) : PublishersError
}