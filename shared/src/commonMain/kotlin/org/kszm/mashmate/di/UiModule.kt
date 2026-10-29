package org.kszm.mashmate.di

import kotlinx.datetime.TimeZone
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.kszm.mashmate.ui.home.HomeViewModel

/** The screens' view models. Needs [appModule] for the services. */
val uiModule = module {
    // Asked each time, so a view model created after the user changed the time zone uses the new one.
    factory { TimeZone.currentSystemDefault() }

    viewModelOf(::HomeViewModel)
}
