package com.yandey.kmplate.feature.publishers.data.remote.resource

import io.ktor.resources.Resource
import kotlinx.serialization.Serializable

/** `GET v4/info/` of the Spaceflight News API v4, relative to the environment's base URL (ADR 0016): what the API covers. */
@Serializable
@Resource("v4/info/")
internal class NewsInfo