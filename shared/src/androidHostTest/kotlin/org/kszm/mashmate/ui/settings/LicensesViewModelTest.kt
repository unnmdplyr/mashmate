package org.kszm.mashmate.ui.settings

import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.kszm.mashmate.ui.ViewModelScope
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class LicensesViewModelTest {

    private val scope = ViewModelScope()
    private val stax = LicenseEntry.single("javax.xml.stream:stax-api", "StAX API", "1.0-2", "", "", null, LicenseKind.LIBRARY, emptyList())
    private val lucide = LicenseEntry.single("icons:lucide", "Lucide icons", "", "", "", null, LicenseKind.ASSET, emptyList())
    private val source = object : LicenseSource {
        override suspend fun load() = listOf(stax, lucide)
    }

    @AfterTest
    fun tearDown() = scope.close()

    @Test
    fun theListIsSplitIntoSections() = runTest {
        val sections = scope.track(LicensesViewModel(source)).sections.filterNotNull().first()

        assertEquals(LicenseSections(assets = listOf(lucide), libraries = listOf(stax)), sections)
    }

    @Test
    fun anEntryIsFoundByIdOrReportedMissing() = runTest {
        assertEquals(LicenseState.Loaded(stax), scope.track(LicenseViewModel(stax.id, source)).state.first { it != LicenseState.Loading })
        assertEquals(LicenseState.Missing, scope.track(LicenseViewModel("gone", source)).state.first { it != LicenseState.Loading })
    }
}
