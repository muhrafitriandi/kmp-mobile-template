package com.yandey.kmplate.feature.registration.domain.model

/** A saved profile. The password is never part of it: a real app sends it to its backend once and keeps nothing. */
data class Profile(
    val username: String,
    val email: String,
    val age: Int,
)

/** What the form submits: already parsed (age is an `Int`) and normalized (username and email lowercased). */
data class NewProfile(
    val username: String,
    val email: String,
    val age: Int,
    val password: String,
)