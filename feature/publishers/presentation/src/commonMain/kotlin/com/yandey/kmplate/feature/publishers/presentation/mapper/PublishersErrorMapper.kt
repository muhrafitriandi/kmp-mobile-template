package com.yandey.kmplate.feature.publishers.presentation.mapper

import com.yandey.kmplate.core.presentation.error.toMessage
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.feature.publishers.domain.model.PublishersError

internal fun PublishersError.toMessage(): UiText = when (this) {
    is PublishersError.Data -> error.toMessage()
}