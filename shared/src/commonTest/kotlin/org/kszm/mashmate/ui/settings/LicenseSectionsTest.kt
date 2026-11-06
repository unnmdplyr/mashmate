package org.kszm.mashmate.ui.settings

import kotlin.test.Test
import kotlin.test.assertEquals

class LicenseSectionsTest {

    private fun entry(name: String, kind: LicenseKind = LicenseKind.LIBRARY, vararg licenses: String) =
        LicenseEntry(name, name, "1.0", "", "", null, kind, licenses.map { LicenseText(it, "text", null) })

    @Test
    fun fontsAndIconsAreApartFromLibrariesAndEachIsSortedByNameIgnoringCase() {
        val sections = LicenseSections.of(
            listOf(entry("koin"), entry("Lucide icons", LicenseKind.ASSET), entry("FastExcel"), entry("IBM Plex Mono", LicenseKind.ASSET)),
        )

        assertEquals(listOf("IBM Plex Mono", "Lucide icons"), sections.assets.map { it.name })
        assertEquals(listOf("FastExcel", "koin"), sections.libraries.map { it.name })
    }

    @Test
    fun severalLicensesAreNamedTogether() {
        assertEquals("MIT / ISC", entry("x", LicenseKind.LIBRARY, "MIT", "ISC").licenseNames)
    }

    @Test
    fun theChipUsesTheSpdxIdWhenThereIsOne() {
        val entry = entry("x").copy(
            licenses = listOf(LicenseText("Apache License 2.0", "", null, "Apache-2.0"), LicenseText("Custom", "", null)),
        )

        assertEquals("Apache-2.0 / Custom", entry.licenseIds)
    }
}
