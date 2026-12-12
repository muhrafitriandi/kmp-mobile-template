package com.yandey.kmplate.feature.registration.data.mapper

import com.yandey.kmplate.feature.registration.data.local.StoredProfile
import com.yandey.kmplate.feature.registration.domain.model.Profile

internal fun StoredProfile.toDomain(): Profile = Profile(username = username, email = email, age = age)

internal fun Profile.toStored(): StoredProfile = StoredProfile(username = username, email = email, age = age)