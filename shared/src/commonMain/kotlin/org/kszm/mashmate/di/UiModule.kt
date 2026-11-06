package org.kszm.mashmate.di

import kotlinx.datetime.TimeZone
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.kszm.mashmate.ui.barrel.BarrelFormViewModel
import org.kszm.mashmate.ui.barrel.BarrelViewModel
import org.kszm.mashmate.ui.home.HomeViewModel
import org.kszm.mashmate.ui.settings.LicenseViewModel
import org.kszm.mashmate.ui.settings.LicensesViewModel
import org.kszm.mashmate.ui.settings.SettingsViewModel

/**
 * The screens' view models. Needs [appModule] for the services, and the platform's module for the file transfer,
 * the licenses list and the app's details.
 */
val uiModule = module {
    // Asked each time, so a view model created after the user changed the time zone uses the new one.
    factory { TimeZone.currentSystemDefault() }

    viewModelOf(::HomeViewModel)
    // Each takes the screen's argument, passed with parametersOf.
    viewModel { params -> BarrelViewModel(params.get(), get(), get(), get()) }
    viewModel { params -> BarrelFormViewModel(params.get(), get(), get(), get()) }
    viewModelOf(::SettingsViewModel)
    viewModelOf(::LicensesViewModel)
    viewModel { params -> LicenseViewModel(params.get(), get()) }
}
