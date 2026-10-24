package org.kszm.mashmate.di

import android.content.Context
import androidx.room3.Room
import org.koin.dsl.module
import org.kszm.mashmate.data.db.MashMateDatabase
import org.kszm.mashmate.data.db.buildMashMateDatabase

/** The app's database file in the app's private storage. Needs the Android context from Koin. */
val databaseModule = module {
    single {
        val context = get<Context>()
        Room.databaseBuilder<MashMateDatabase>(context, context.getDatabasePath(MashMateDatabase.FILE_NAME).absolutePath)
            .buildMashMateDatabase()
    }
}
