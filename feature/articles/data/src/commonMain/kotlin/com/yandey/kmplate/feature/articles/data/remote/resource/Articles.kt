package com.yandey.kmplate.feature.articles.data.remote.resource

import io.ktor.resources.Resource
import kotlinx.serialization.Serializable

/**
 * `GET v4/articles/` of the Spaceflight News API v4, relative to the environment's base URL (ADR 0016).
 * The trailing slash is written as the API serves the path: the client follows no redirects (`followRedirects = false`).
 * Query parameters follow the declaration order; a `null` one is left out of the URL.
 */
@Serializable
@Resource("v4/articles/")
internal class Articles(
    val limit: Int? = null,
    val offset: Int? = null,
    /** Only articles whose title or summary contains these words. */
    val search: String? = null,
) {
    /** `GET v4/articles/{id}/`: one article; HTTP 404 when there is none. */
    @Serializable
    @Resource("{id}/")
    class ById(
        val id: Long,
        val parent: Articles = Articles(),
    )
}