package org.kszm.mashmate.ui.navigation

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

/** The app's screens. They are serializable so the back stack survives rotation and process death. */
@Serializable
data object HomeRoute : NavKey

@Serializable
data object SettingsRoute : NavKey

@Serializable
data class BarrelRoute(val barrelId: String) : NavKey

@Serializable
data class NewBarrelRoute(val yearId: String) : NavKey

@Serializable
data class EditBarrelRoute(val barrelId: String) : NavKey

@Serializable
data object LicensesRoute : NavKey

/** One entry of the licenses list, by its id. */
@Serializable
data class LicenseRoute(val id: String) : NavKey

/** Every route must be registered here to be saved. */
internal val routeSaving = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(HomeRoute::class, HomeRoute.serializer())
            subclass(SettingsRoute::class, SettingsRoute.serializer())
            subclass(BarrelRoute::class, BarrelRoute.serializer())
            subclass(NewBarrelRoute::class, NewBarrelRoute.serializer())
            subclass(EditBarrelRoute::class, EditBarrelRoute.serializer())
            subclass(LicensesRoute::class, LicensesRoute.serializer())
            subclass(LicenseRoute::class, LicenseRoute.serializer())
        }
    }
}

/** The tab a route belongs to, or null for a screen without the bottom bar. */
internal fun NavKey.tab(): Tab? = when (this) {
    HomeRoute -> Tab.HOME
    SettingsRoute -> Tab.SETTINGS
    else -> null
}
