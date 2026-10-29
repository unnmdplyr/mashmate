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

/** Every route must be registered here to be saved. */
internal val routeSaving = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(HomeRoute::class, HomeRoute.serializer())
            subclass(SettingsRoute::class, SettingsRoute.serializer())
        }
    }
}

/** The tab a route belongs to, or null for a screen without the bottom bar. */
internal fun NavKey.tab(): Tab? = when (this) {
    HomeRoute -> Tab.HOME
    SettingsRoute -> Tab.SETTINGS
    else -> null
}
