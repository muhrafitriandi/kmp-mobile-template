package com.yandey.kmplate.feature.publishers.domain.model

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.validation.ValidationError

/** What can go wrong in the publishers feature (kmp-error-handling). Add its business errors here as the API defines them. */
sealed interface PublishersError : Error {
    /** A use case's own check rejected an input: the screen let through something the rules don't accept. */
    data class InvalidInput(val error: ValidationError) : PublishersError

    data class Data(val error: DataError) : PublishersError
}