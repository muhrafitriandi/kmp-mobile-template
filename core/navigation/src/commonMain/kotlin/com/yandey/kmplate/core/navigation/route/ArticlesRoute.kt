package com.yandey.kmplate.core.navigation.route

import com.yandey.kmplate.core.navigation.NavRoute
import kotlinx.serialization.Serializable

/** The articles feature's destinations. Routes carry ids, never domain models (kmp-navigation). */
@Serializable // on the group too: subclassesOfSealed needs the sealed serializer
sealed interface ArticlesRoute : NavRoute {
    /** The article list: the start route. */
    @Serializable
    data object List : ArticlesRoute

    /**
     * One article.
     *
     * @property articleId The article's id.
     */
    @Serializable
    data class Detail(val articleId: Long) : ArticlesRoute
}