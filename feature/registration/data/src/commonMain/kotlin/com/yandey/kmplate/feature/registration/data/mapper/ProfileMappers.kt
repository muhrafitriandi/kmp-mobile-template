package com.yandey.kmplate.feature.registration.data.mapper

import com.yandey.kmplate.feature.registration.data.local.StoredProfile
import com.yandey.kmplate.feature.registration.data.local.StoredProfileStatus
import com.yandey.kmplate.feature.registration.data.sync.ProfileWrite
import com.yandey.kmplate.feature.registration.domain.model.Profile
import com.yandey.kmplate.feature.registration.domain.model.ProfileStatus

internal fun StoredProfile.toDomain(): Profile =
    Profile(username = username, email = email, age = age, status = status.toDomain(), country = country, photoId = photoId)

internal fun Profile.toStored(): StoredProfile =
    StoredProfile(username = username, email = email, age = age, status = status.toStored(), country = country, photoId = photoId)

/** What the queue sends: the profile without its status, which is the device's, not the server's. */
internal fun Profile.toWrite(): ProfileWrite = ProfileWrite(username = username, email = email, age = age)

private fun StoredProfileStatus.toDomain(): ProfileStatus = when (this) {
    StoredProfileStatus.SENT -> ProfileStatus.Sent
    StoredProfileStatus.PENDING -> ProfileStatus.Pending
    StoredProfileStatus.REJECTED -> ProfileStatus.Rejected
}

private fun ProfileStatus.toStored(): StoredProfileStatus = when (this) {
    ProfileStatus.Sent -> StoredProfileStatus.SENT
    ProfileStatus.Pending -> StoredProfileStatus.PENDING
    ProfileStatus.Rejected -> StoredProfileStatus.REJECTED
}