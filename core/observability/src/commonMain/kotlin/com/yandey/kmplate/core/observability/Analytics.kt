package com.yandey.kmplate.core.observability

/** Product analytics. Events never carry personal data. A vendor SDK implements it later, through an ADR. */
public interface Analytics {
    public fun logEvent(name: String, params: Map<String, String> = emptyMap())

    public fun setUserProperty(name: String, value: String?)
}