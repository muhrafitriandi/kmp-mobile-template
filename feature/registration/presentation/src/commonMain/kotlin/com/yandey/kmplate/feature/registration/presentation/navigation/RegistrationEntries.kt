package com.yandey.kmplate.feature.registration.presentation.navigation

import androidx.navigation3.runtime.EntryProviderScope
import com.yandey.kmplate.core.navigation.NavRoute
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.navigation.route.RegistrationRoute
import com.yandey.kmplate.feature.registration.presentation.country.CountryPickerEntry
import com.yandey.kmplate.feature.registration.presentation.create.CreateProfileEntry

/** The feature's screens; `App()` calls this once inside its `NavigationHost`. */
fun EntryProviderScope<NavRoute>.registrationEntries(navigator: Navigator) {
    entry<RegistrationRoute.CreateProfile> { CreateProfileEntry(navigator) }
    entry<RegistrationRoute.PickCountry> { route -> CountryPickerEntry(route, navigator) }
}