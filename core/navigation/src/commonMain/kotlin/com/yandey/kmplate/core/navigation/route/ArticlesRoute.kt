package com.yandey.kmplate.core.navigation.route

import com.yandey.kmplate.core.navigation.NavRoute
import kotlinx.serialization.Serializable

/** The articles feature's destinations. Routes carry ids, never domain models (kmp-navigation). */
@Serializable // on the group too: subclassesOfSealed needs the sealed serializer
public sealed interface ArticlesRoute : NavRoute {
    @Serializable
    public data object List : ArticlesRoute

    @Serializable
    public data class Detail(val articleId: Long) : ArticlesRoute
}