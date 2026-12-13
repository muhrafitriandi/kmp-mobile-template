package com.yandey.kmplate.feature.registration.data.di

import com.yandey.kmplate.core.datastore.KeyValueStore
import com.yandey.kmplate.core.datastore.KeyValueStoreFactory
import com.yandey.kmplate.feature.registration.data.local.ProfileFiles
import com.yandey.kmplate.feature.registration.data.local.ProfilePreferences
import com.yandey.kmplate.feature.registration.data.local.ProfilePreferencesSerializer
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

@Module
@ComponentScan("com.yandey.kmplate.feature.registration.data")
@Configuration
class RegistrationDataModule {
    @Single
    internal fun profileStore(factory: KeyValueStoreFactory): KeyValueStore<ProfilePreferences> = factory.create(ProfileFiles.PROFILE, ProfilePreferencesSerializer)
}