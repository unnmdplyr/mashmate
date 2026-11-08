package org.kszm.mashmate.ui.settings

import kotlin.test.Test
import kotlin.test.assertEquals

class LicenseSectionsTest {

    private val apache = LicenseText("Apache License 2.0", "Apache text", null, "Apache-2.0")

    private fun entry(
        name: String,
        kind: LicenseKind = LicenseKind.LIBRARY,
        id: String = name,
        version: String = "1.0",
        author: String = "",
        licenses: List<LicenseText> = listOf(apache),
    ) = LicenseEntry.single(id, name, version, author, "", null, kind, licenses)

    @Test
    fun fontsAndIconsAreApartFromLibrariesAndEachIsSortedByNameIgnoringCase() {
        val sections = LicenseSections.of(
            listOf(entry("koin"), entry("Lucide icons", LicenseKind.ASSET), entry("FastExcel"), entry("IBM Plex Mono", LicenseKind.ASSET)),
        )

        assertEquals(listOf("IBM Plex Mono", "Lucide icons"), sections.assets.map { it.name })
        assertEquals(listOf("FastExcel", "koin"), sections.libraries.map { it.name })
    }

    @Test
    fun modulesWithTheSameNameAreOneEntryListingThemAll() {
        val sections = LicenseSections.of(
            listOf(
                entry("Koin", id = "io.insert-koin:koin-core", version = "4.2.2", author = "Kotzilla"),
                entry("Compose UI", id = "org.jetbrains.compose.ui:ui", version = "1.12.2", author = "Compose Multiplatform Team"),
                entry("Koin", id = "io.insert-koin:koin-android", version = "4.2.2", author = "Kotzilla"),
                entry("Compose UI", id = "androidx.compose.ui:ui", version = "1.12.1", author = "The Android Open Source Project"),
            ),
        )

        val (compose, koin) = sections.libraries
        assertEquals(
            listOf(LicenseModule("io.insert-koin:koin-android", "4.2.2"), LicenseModule("io.insert-koin:koin-core", "4.2.2")),
            koin.modules,
        )
        assertEquals(listOf(apache), koin.licenses)
        assertEquals("4.2.2 · 2 modules · Kotzilla", koin.details())
        assertEquals("1.12.1 / 1.12.2", compose.versions)
        assertEquals("The Android Open Source Project / Compose Multiplatform Team", compose.author)
    }

    @Test
    fun differingLicensesOfMergedModulesAreAllKept() {
        val mit = LicenseText("MIT License", "MIT text", null, "MIT")
        val merged = LicenseEntry.merge(listOf(entry("X", id = "a"), entry("X", id = "b", licenses = listOf(apache, mit)))).single()

        assertEquals("Apache-2.0 / MIT", merged.licenseIds)
    }

    @Test
    fun aMergedEntryIsFoundByAnyOfItsModules() {
        val sections = LicenseSections.of(listOf(entry("Koin", id = "koin-core"), entry("Koin", id = "koin-android")))

        assertEquals(listOf("koin-android", "koin-core"), sections.find("koin-core")?.modules?.map { it.id })
        assertEquals(sections.find("koin-core"), sections.find("koin-android"))
        assertEquals(null, sections.find("gone"))
    }

    @Test
    fun theChipUsesTheSpdxIdWhenThereIsOne() {
        val entry = entry("x", licenses = listOf(apache, LicenseText("Custom", "", null)))

        assertEquals("Apache-2.0 / Custom", entry.licenseIds)
        assertEquals("Apache License 2.0 / Custom", entry.licenseNames)
    }
}
