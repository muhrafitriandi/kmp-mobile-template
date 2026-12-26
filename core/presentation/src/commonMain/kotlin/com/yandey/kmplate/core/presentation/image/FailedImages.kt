package com.yandey.kmplate.core.presentation.image

/**
 * The pictures whose last download failed, for as long as the app runs. A row that scrolls away forgets its state, so
 * [RemoteImage] asks here whether to start with its fallback or with a plain surface. Only used on the main thread.
 */
internal object FailedImages {
    /** Far more than a user scrolls past. The one that failed first goes first. */
    const val LIMIT: Int = 500
    private val urls = LinkedHashSet<String>()

    operator fun contains(url: String): Boolean = url in urls

    operator fun plusAssign(url: String) {
        urls += url
        if (urls.size > LIMIT) urls.remove(urls.first())
    }

    operator fun minusAssign(url: String) {
        urls -= url
    }

    fun clear() = urls.clear()
}