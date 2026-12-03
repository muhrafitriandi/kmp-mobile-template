package com.yandey.kmplate.feature.articles.data.remote

/** Paths and query names of the Spaceflight News API v4, relative to the environment's base URL. */
internal object ArticlesEndpoints {
    const val ARTICLES = "v4/articles/"

    object Query {
        const val LIMIT = "limit"
        const val OFFSET = "offset"
    }
}