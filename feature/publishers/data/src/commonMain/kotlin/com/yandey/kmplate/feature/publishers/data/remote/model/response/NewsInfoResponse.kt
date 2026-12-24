package com.yandey.kmplate.feature.publishers.data.remote.model.response

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** What the API covers; [newsSites] are the publishers' names. Required: a body without them is an error, not an empty list. */
@Serializable
internal data class NewsInfoResponse(@SerialName("news_sites") val newsSites: List<String>)