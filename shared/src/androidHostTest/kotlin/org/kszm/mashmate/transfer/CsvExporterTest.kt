package org.kszm.mashmate.transfer

import com.jsoizo.kotlincsv.csvReader
import kotlinx.coroutines.test.runTest
import org.kszm.mashmate.service.BarrelInput
import org.kszm.mashmate.service.SampleInput
import org.kszm.mashmate.service.ServiceFixture
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class CsvExporterTest {

    private val fixture = ServiceFixture()
    private val exporter = fixture.csvExporter

    @AfterTest
    fun tearDown() = fixture.close()

    @Test
    fun emptyDatabaseExportsHeadersOnly() = runTest {
        val (export, summary) = exporter.export()

        assertEquals(ExportSummary(0, 0, 0), summary)
        assertEquals("id,value,createdAt,updatedAt\r\n", export.years)
        assertEquals("id,yearId,name,note,fruitType,volumeLiters,addedAt,createdAt,updatedAt,closed,closedAt,closedNote\r\n", export.barrels)
        assertEquals("id,barrelId,takenAt,temperatureC,ph,brix,note,createdAt,updatedAt\r\n", export.samples)
    }

    @Test
    fun exportsEveryTableInTheAgreedLayout() = runTest {
        val year = fixture.years.createYear(2026)
        val barrel = fixture.barrels.createBarrel(
            year.id,
            BarrelInput(name = "Körte", note = "Williams, \"dry\"", fruitType = "Pear", addedAt = Instant.parse("2026-09-28T06:00:00Z")),
        )
        fixture.samples.createSample(
            barrel.id,
            SampleInput(takenAt = Instant.parse("2026-09-28T08:10:00Z"), temperatureC = 18.5, brix = 15.0, note = "Mash filled"),
        )

        val (export, summary) = exporter.export()

        assertEquals(ExportSummary(years = 1, barrels = 1, samples = 1), summary)
        val now = "2026-09-28T08:00:00Z"
        assertEquals(
            "id,value,createdAt,updatedAt\r\n" +
                "id1,2026,$now,$now\r\n",
            export.years,
        )
        // A field with a comma or quote is quoted, inner quotes doubled; a missing value is empty.
        assertEquals(
            "id,yearId,name,note,fruitType,volumeLiters,addedAt,createdAt,updatedAt,closed,closedAt,closedNote\r\n" +
                "id2,id1,Körte,\"Williams, \"\"dry\"\"\",Pear,,2026-09-28T06:00:00Z,$now,$now,false,,\r\n",
            export.barrels,
        )
        assertEquals(
            "id,barrelId,takenAt,temperatureC,ph,brix,note,createdAt,updatedAt\r\n" +
                "id3,id2,2026-09-28T08:10:00Z,18.5,,15.0,Mash filled,$now,$now\r\n",
            export.samples,
        )
    }

    @Test
    fun rowsAreExportedOldestFirst() = runTest {
        fixture.years.createYear(2026)
        fixture.years.createYear(2024)
        fixture.years.createYear(2025)

        val values = csvReader().readAll(exporter.export().files.years).drop(1).map { it[1] }

        assertEquals(listOf("2024", "2025", "2026"), values)
    }

    @Test
    fun aNoteWithALineBreakSurvivesReadingBack() = runTest {
        val year = fixture.years.createYear(2026)
        fixture.barrels.createBarrel(
            year.id,
            BarrelInput(name = "Plum 1", note = "First line\nsecond line", addedAt = Instant.parse("2026-09-28T06:00:00Z")),
        )

        val rows = csvReader().readAll(exporter.export().files.barrels)

        assertEquals("First line\nsecond line", rows[1][3])
    }

    @Test
    fun filesAreNamedPerTable() = runTest {
        assertEquals(listOf("years.csv", "barrels.csv", "samples.csv"), exporter.export().files.files().keys.toList())
    }
}
