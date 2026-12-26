package com.yandey.kmplate.feature.registration.domain.model

/** A saved profile. The password is never part of it: a real app sends it to its backend once and keeps nothing. */
data class Profile(
    val username: String,
    val email: String,
    val age: Int,
    val status: ProfileStatus,
    /** An ISO 3166-1 alpha-2 code, or null when none was chosen. */
    val country: String? = null,
    /** The server's name for the uploaded photo, or null when there is none. */
    val photoId: String? = null,
)

/** Where a profile is: on the server, or saved on the device until it can be sent (ADR 0027). */
enum class ProfileStatus {
    /** The server has it. */
    Sent,

    /** Saved on the device while offline: it is sent once the network is back. */
    Pending,

    /** Sent once the network was back, and refused by the server (say, its username was taken by then). */
    Rejected,
}

/** What the form submits: already parsed (age is an `Int`) and normalized (username and email lowercased). */
data class NewProfile(
    val username: String,
    val email: String,
    val age: Int,
    val password: String,
    /** An ISO 3166-1 alpha-2 code, or null when none was chosen. */
    val country: String? = null,
    /** The server's name for the uploaded photo, or null when there is none. */
    val photoId: String? = null,
)