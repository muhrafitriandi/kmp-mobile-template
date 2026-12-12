package com.yandey.kmplate.core.testing.network

import io.ktor.resources.serialization.ResourcesFormat
import io.ktor.resources.href as ktorHref

/**
 * The path and query that the client appends to the base URL for [resource], built with the same default
 * `ResourcesFormat` as `createHttpClient`'s `Resources` plugin, so a test pins a resource's URL without an `HttpClient`
 * (ADR 0016). Ktor writes a leading `/`; the client still resolves the path under the base URL's own path
 * (`ResourcesTest` in `core:network`), so the slash is dropped here and the result reads like the `@Resource` path.
 */
inline fun <reified T : Any> href(resource: T): String = ktorHref(ResourcesFormat(), resource).removePrefix("/")