package com.yandey.kmplate.feature.registration.data.local

import com.yandey.kmplate.core.datastore.KeyValueStore
import com.yandey.kmplate.core.datastore.KeyValueStoreFactory
import org.koin.core.annotation.Single

/** The profile file: its own class, so Koin tells it from every other store without a name. Encrypted: it holds an email address. Created once. */
@Single
internal class ProfileStore(factory: KeyValueStoreFactory) :
    KeyValueStore<ProfilePreferences> by factory.createPersistent(ProfileFiles.PROFILE, ProfilePreferencesSerializer, encrypted = true)

/** The kept profile's username once the server has it: the backend's own record of who registered. */
internal suspend fun ProfileStore.sentUsername(): String? = current().profile?.takeIf { it.status == StoredProfileStatus.SENT }?.username