package org.kszm.mashmate

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import org.kszm.mashmate.ui.barrel.BarrelFormMode
import org.kszm.mashmate.ui.barrel.BarrelFormScreen
import org.kszm.mashmate.ui.barrel.BarrelScreen
import org.kszm.mashmate.ui.home.HomeScreen
import org.kszm.mashmate.ui.navigation.BarrelRoute
import org.kszm.mashmate.ui.navigation.BottomBarClearance
import org.kszm.mashmate.ui.navigation.EditBarrelRoute
import org.kszm.mashmate.ui.navigation.HomeRoute
import org.kszm.mashmate.ui.navigation.LicenseRoute
import org.kszm.mashmate.ui.navigation.LicensesRoute
import org.kszm.mashmate.ui.navigation.MainBottomBar
import org.kszm.mashmate.ui.navigation.NewBarrelRoute
import org.kszm.mashmate.ui.navigation.SettingsRoute
import org.kszm.mashmate.ui.navigation.Tab
import org.kszm.mashmate.ui.navigation.routeSaving
import org.kszm.mashmate.ui.navigation.tab
import org.kszm.mashmate.ui.settings.LicenseScreen
import org.kszm.mashmate.ui.settings.LicensesScreen
import org.kszm.mashmate.ui.settings.SettingsScreen
import org.kszm.mashmate.ui.theme.MashMateTheme

/**
 * The app: screens on a back stack that starts with Home, and the floating bottom bar over the tab screens.
 * Home always stays at the bottom of the stack, so Back from Settings returns to Home. A screen that closes itself
 * removes its own entry, so a second close (e.g. Back tapped twice) cannot remove the screen below it.
 */
@Composable
fun App() {
    MashMateTheme {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            val backStack = rememberNavBackStack(routeSaving, HomeRoute)
            val screenPadding = WindowInsets.safeDrawing.asPaddingValues()
            val tabPadding = tabScreenPadding()
            Box {
                NavDisplay(
                    backStack = backStack,
                    onBack = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) },
                    entryDecorators = listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        rememberViewModelStoreNavEntryDecorator(),
                    ),
                    entryProvider = entryProvider {
                        entry<HomeRoute> {
                            HomeScreen(
                                tabPadding,
                                onOpenBarrel = { backStack.add(BarrelRoute(it)) },
                                onAddBarrel = { backStack.add(NewBarrelRoute(it)) },
                            )
                        }
                        entry<SettingsRoute> { SettingsScreen(tabPadding, onOpenLicenses = { backStack.add(LicensesRoute) }) }
                        entry<LicensesRoute> {
                            LicensesScreen(screenPadding, onBack = { backStack.remove(LicensesRoute) }, onOpen = { backStack.add(LicenseRoute(it)) })
                        }
                        entry<LicenseRoute> { route ->
                            LicenseScreen(route.id, screenPadding, onBack = { backStack.remove(route) })
                        }
                        entry<BarrelRoute> { route ->
                            BarrelScreen(
                                route.barrelId,
                                screenPadding,
                                onBack = { backStack.remove(route) },
                                onEdit = { backStack.add(EditBarrelRoute(route.barrelId)) },
                            )
                        }
                        entry<NewBarrelRoute> { route ->
                            BarrelFormScreen(BarrelFormMode.New(route.yearId), screenPadding, onClose = { backStack.remove(route) })
                        }
                        entry<EditBarrelRoute> { route ->
                            BarrelFormScreen(BarrelFormMode.Edit(route.barrelId), screenPadding, onClose = { backStack.remove(route) })
                        }
                    },
                )
                val tab = backStack.lastOrNull()?.tab()
                if (tab != null) {
                    MainBottomBar(tab, onSelect = { backStack.showTab(it) }, Modifier.align(Alignment.BottomCenter))
                }
            }
        }
    }
}

private fun NavBackStack<NavKey>.showTab(tab: Tab) {
    while (size > 1) removeAt(lastIndex)
    if (tab == Tab.SETTINGS) add(SettingsRoute)
}

/** The system bars' insets, plus room for the bottom bar. */
@Composable
private fun tabScreenPadding(): PaddingValues {
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    val direction = LocalLayoutDirection.current
    return PaddingValues(
        start = insets.calculateStartPadding(direction),
        top = insets.calculateTopPadding(),
        end = insets.calculateEndPadding(direction),
        bottom = insets.calculateBottomPadding() + BottomBarClearance,
    )
}
