package org.kszm.mashmate.di

import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import org.kszm.mashmate.data.BarrelRepository
import org.kszm.mashmate.data.RoomBarrelRepository
import org.kszm.mashmate.data.RoomSampleRepository
import org.kszm.mashmate.data.RoomTransactionRunner
import org.kszm.mashmate.data.RoomYearRepository
import org.kszm.mashmate.data.SampleRepository
import org.kszm.mashmate.data.YearRepository
import org.kszm.mashmate.data.db.MashMateDatabase
import org.kszm.mashmate.service.BarrelService
import org.kszm.mashmate.service.DefaultBarrelService
import org.kszm.mashmate.service.DefaultSampleService
import org.kszm.mashmate.service.DefaultYearService
import org.kszm.mashmate.service.IdGenerator
import org.kszm.mashmate.service.SampleService
import org.kszm.mashmate.service.TransactionRunner
import org.kszm.mashmate.service.YearService
import org.kszm.mashmate.transfer.CsvExporter
import org.kszm.mashmate.transfer.CsvImporter
import kotlin.time.Clock

/** The backend. Needs a [MashMateDatabase] from another module (the app's file database, or an in-memory one in tests). */
val appModule = module {
    single<Clock> { Clock.System }
    single { IdGenerator.Uuids }

    single { get<MashMateDatabase>().yearDao() }
    single { get<MashMateDatabase>().barrelDao() }
    single { get<MashMateDatabase>().sampleDao() }

    singleOf(::RoomYearRepository) { bind<YearRepository>() }
    singleOf(::RoomBarrelRepository) { bind<BarrelRepository>() }
    singleOf(::RoomSampleRepository) { bind<SampleRepository>() }
    singleOf(::RoomTransactionRunner) { bind<TransactionRunner>() }

    singleOf(::DefaultYearService) { bind<YearService>() }
    singleOf(::DefaultBarrelService) { bind<BarrelService>() }
    singleOf(::DefaultSampleService) { bind<SampleService>() }

    singleOf(::CsvExporter)
    singleOf(::CsvImporter)
}
