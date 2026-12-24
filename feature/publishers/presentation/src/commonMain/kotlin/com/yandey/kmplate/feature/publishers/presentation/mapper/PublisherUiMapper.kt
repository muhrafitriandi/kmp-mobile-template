package com.yandey.kmplate.feature.publishers.presentation.mapper

import com.yandey.kmplate.feature.publishers.domain.model.Publisher
import com.yandey.kmplate.feature.publishers.presentation.model.PublisherUiModel

internal fun Publisher.toUiModel(): PublisherUiModel = PublisherUiModel(id = id, title = title)