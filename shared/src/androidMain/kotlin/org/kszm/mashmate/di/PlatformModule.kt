package org.kszm.mashmate.di

import android.content.Context
import androidx.room3.Room
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import org.kszm.mashmate.data.db.MashMateDatabase
import org.kszm.mashmate.data.db.buildMashMateDatabase
import org.kszm.mashmate.transfer.AndroidDataTransfer
import org.kszm.mashmate.transfer.DataTransfer
import org.kszm.mashmate.transfer.XlsxExporter
import org.kszm.mashmate.transfer.XlsxImporter
import org.kszm.mashmate.ui.settings.AboutLibrariesSource
import org.kszm.mashmate.ui.settings.AppInfo
import org.kszm.mashmate.ui.settings.LicenseSource

/**
 * Android-only parts: the database file in the app's private storage, XLSX export and import, files picked by
 * the user, the licenses list and the app's version. Needs the Android context.
 */
val platformModule = module {
    single {
        val context = get<Context>()
        Room.databaseBuilder<MashMateDatabase>(context, context.getDatabasePath(MashMateDatabase.FILE_NAME).absolutePath)
            .buildMashMateDatabase()
    }
    singleOf(::XlsxExporter)
    singleOf(::XlsxImporter)
    singleOf(::AndroidDataTransfer) { bind<DataTransfer>() }
    singleOf(::AboutLibrariesSource) { bind<LicenseSource>() }
    single {
        val context = get<Context>()
        AppInfo(context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty())
    }
}
