package org.kszm.mashmate

import android.app.Application
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.kszm.mashmate.di.appModule
import org.kszm.mashmate.di.databaseModule

class MashMateApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidLogger()
            androidContext(this@MashMateApplication)
            modules(databaseModule, appModule)
        }
    }
}
