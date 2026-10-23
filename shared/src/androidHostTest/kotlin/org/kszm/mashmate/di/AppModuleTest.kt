package org.kszm.mashmate.di

import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.test.verify.verify
import kotlin.test.Test

class AppModuleTest {

    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun appModuleDefinitionsCanBeResolved() {
        appModule.verify()
    }
}
