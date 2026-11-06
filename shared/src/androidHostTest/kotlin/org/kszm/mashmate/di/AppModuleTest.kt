package org.kszm.mashmate.di

import androidx.room3.Room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.koin.test.verify.verify
import org.kszm.mashmate.data.db.MashMateDatabase
import org.kszm.mashmate.data.db.buildMashMateDatabase
import org.kszm.mashmate.service.BarrelInput
import org.kszm.mashmate.service.BarrelService
import org.kszm.mashmate.service.SampleService
import org.kszm.mashmate.service.YearService
import org.kszm.mashmate.transfer.DataTransfer
import org.kszm.mashmate.ui.barrel.BarrelFormMode
import org.kszm.mashmate.ui.settings.LicenseSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock

class AppModuleTest {

    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun appModuleDefinitionsCanBeResolved() {
        // The database comes from the platform's module, so it is declared as provided from outside.
        appModule.verify(extraTypes = listOf(MashMateDatabase::class))
    }

    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun uiModuleDefinitionsCanBeResolved() {
        // The services and the clock come from appModule, the transfer, licenses and app details from the platform's
        // module; the screen arguments from parametersOf.
        uiModule.verify(
            extraTypes = listOf(
                YearService::class, BarrelService::class, SampleService::class, Clock::class,
                DataTransfer::class, LicenseSource::class,
                String::class, BarrelFormMode::class,
            ),
        )
    }

    @Test
    fun servicesWorkWhenWiredByKoin() = runTest {
        val testDatabase = module {
            single { Room.inMemoryDatabaseBuilder<MashMateDatabase>().buildMashMateDatabase() }
        }
        val koin = koinApplication { modules(testDatabase, appModule) }.koin

        val year = koin.get<YearService>().createYear(2026)
        koin.get<BarrelService>().createBarrel(year.id, BarrelInput(name = "Plum 1", addedAt = Clock.System.now()))

        assertEquals(36, year.id.length) // a UUID
        assertEquals(listOf("Plum 1"), koin.get<BarrelService>().observeBarrels(year.id).first().map { it.name })
        koin.get<MashMateDatabase>().close()
    }
}
