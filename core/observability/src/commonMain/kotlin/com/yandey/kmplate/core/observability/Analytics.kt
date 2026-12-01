package com.yandey.kmplate.core.observability

/** Product analytics. Events never carry personal data. A vendor SDK implements it later, through an ADR. */
interface Analytics {
    fun logEvent(name: String, params: Map<String, String> = emptyMap())

    fun setUserProperty(name: String, value: String?)
}