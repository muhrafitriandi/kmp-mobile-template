package com.yandey.kmplate.feature.publishers.data.remote.resource

import io.ktor.resources.Resource
import kotlinx.serialization.Serializable

/**
 * `v4/info/`, relative to the environment's base URL (ADR 0016). Query parameters are constructor properties,
 * `null` by default so they are left out; sub-paths are nested resources (kmp-network, "Resources").
 */
@Serializable
@Resource("v4/info/")
internal class Publishers