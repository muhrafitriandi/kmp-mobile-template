package com.yandey.kmplate.feature.registration.data.di

import com.yandey.kmplate.core.datastore.KeyValueStore
import com.yandey.kmplate.core.datastore.KeyValueStoreFactory
import com.yandey.kmplate.feature.registration.data.local.ProfileFiles
import com.yandey.kmplate.feature.registration.data.local.ProfilePreferences
import com.yandey.kmplate.feature.registration.data.local.ProfilePreferencesSerializer
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single

@Module
@ComponentScan("com.yandey.kmplate.feature.registration.data")
@Configuration
class RegistrationDataModule {
    /** One store per file, created once. Named by its file: Koin keys a binding by class, without `<…>`. */
    @Single
    @Named(ProfileFiles.PROFILE)
    internal fun profileStore(factory: KeyValueStoreFactory): KeyValueStore<ProfilePreferences> = factory.create(ProfileFiles.PROFILE, ProfilePreferencesSerializer)
}