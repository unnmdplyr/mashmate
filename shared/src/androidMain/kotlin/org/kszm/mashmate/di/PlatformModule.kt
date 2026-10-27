package org.kszm.mashmate.di

import android.content.Context
import androidx.room3.Room
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import org.kszm.mashmate.data.db.MashMateDatabase
import org.kszm.mashmate.data.db.buildMashMateDatabase
import org.kszm.mashmate.transfer.XlsxExporter
import org.kszm.mashmate.transfer.XlsxImporter

/** Android-only parts: the database file in the app's private storage, and XLSX export and import. Needs the Android context. */
val platformModule = module {
    single {
        val context = get<Context>()
        Room.databaseBuilder<MashMateDatabase>(context, context.getDatabasePath(MashMateDatabase.FILE_NAME).absolutePath)
            .buildMashMateDatabase()
    }
    singleOf(::XlsxExporter)
    singleOf(::XlsxImporter)
}
