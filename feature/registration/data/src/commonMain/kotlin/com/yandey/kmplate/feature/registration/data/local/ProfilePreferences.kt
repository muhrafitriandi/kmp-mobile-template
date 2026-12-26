package com.yandey.kmplate.feature.registration.data.local

import com.yandey.kmplate.core.datastore.DataStoreFiles
import com.yandey.kmplate.core.datastore.JsonDataStoreSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The stored shape: no profile until one is created. Never holds the password. */
@Serializable
internal data class ProfilePreferences(@SerialName("profile") val profile: StoredProfile? = null)

@Serializable
internal data class StoredProfile(
    @SerialName("username") val username: String,
    @SerialName("email") val email: String,
    @SerialName("age") val age: Int,
    /** A file from before the offline save has none: those profiles were sent. */
    @SerialName("status") val status: StoredProfileStatus = StoredProfileStatus.SENT,
    /** A file from before the country field has none. */
    @SerialName("country") val country: String? = null,
    /** A file from before the photo has none. */
    @SerialName("photo_id") val photoId: String? = null,
)

/** Stored by name: never rename one after release. */
@Serializable
internal enum class StoredProfileStatus { SENT, PENDING, REJECTED }

internal object ProfilePreferencesSerializer :
    JsonDataStoreSerializer<ProfilePreferences>(ProfilePreferences(), ProfilePreferences.serializer())

internal object ProfileFiles {
    const val PROFILE = "registration_profile" + DataStoreFiles.EXTENSION
}