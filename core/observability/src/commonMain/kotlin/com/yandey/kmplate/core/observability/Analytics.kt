package com.yandey.kmplate.core.observability

/** Product analytics. Events never carry personal data. A vendor SDK implements it later, through an ADR. */
public interface Analytics {
    /** Records event [name] with [params], which never carry personal data. */
    public fun logEvent(name: String, params: Map<String, String> = emptyMap())

    /** Sets user property [name] to [value], or clears it when [value] is null. */
    public fun setUserProperty(name: String, value: String?)
}