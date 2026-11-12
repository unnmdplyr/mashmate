package org.kszm.mashmate.transfer

import kotlinx.coroutines.test.runTest
import org.dhatim.fastexcel.reader.CellType
import org.dhatim.fastexcel.reader.ReadableWorkbook
import org.kszm.mashmate.service.BarrelInput
import org.kszm.mashmate.service.SampleInput
import org.kszm.mashmate.service.ServiceFixture
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** Reads the exported workbook back with FastExcel's reader and checks every sheet. */
class XlsxExporterTest {

    private val fixture = ServiceFixture()

    @AfterTest
    fun tearDown() = fixture.close()

    private suspend fun export(): ByteArray =
        ByteArrayOutputStream().use { out -> fixture.xlsxExporter.export(out); out.toByteArray() }

    /** Each sheet as rows of raw cell values, an empty cell as null, padded to the header's width. */
    private fun read(bytes: ByteArray): Map<String, List<List<String?>>> =
        ReadableWorkbook(ByteArrayInputStream(bytes)).use { workbook ->
            workbook.sheets.toList().associate { sheet ->
                val rows = sheet.read()
                val width = rows.first().cellCount
                sheet.name to rows.map { row -> (0 until width).map { row.getCellRawValue(it).orElse(null)?.ifEmpty { null } } }
            }
        }

    @Test
    fun emptyDatabaseExportsThreeSheetsWithHeaders() = runTest {
        val sheets = read(export())

        assertEquals(listOf("Years", "Barrels", "Samples"), sheets.keys.toList())
        assertEquals(listOf(CsvFormat.YEAR_COLUMNS), sheets["Years"])
        assertEquals(listOf(CsvFormat.BARREL_COLUMNS), sheets["Barrels"])
        assertEquals(listOf(CsvFormat.SAMPLE_COLUMNS), sheets["Samples"])
    }

    @Test
    fun exportsEveryTableWithTheSameColumnsAsCsv() = runTest {
        val year = fixture.years.createYear(2026)
        val barrel = fixture.barrels.createBarrel(
            year.id,
            BarrelInput(name = "Körte", note = "Williams, \"dry\"", volumeLiters = 60, addedAt = Instant.parse("2026-09-28T06:00:00Z")),
        )
        fixture.samples.createSample(
            barrel.id,
            SampleInput(takenAt = Instant.parse("2026-09-28T08:10:00Z"), temperatureC = 18.5, brix = 15.0),
        )

        val sheets = read(export())

        val now = "2026-09-28T08:00:00Z"
        assertEquals(listOf("id1", "2026", now, now), sheets.getValue("Years")[1])
        assertEquals(
            listOf("id2", "id1", "Körte", "Williams, \"dry\"", null, "60", "2026-09-28T06:00:00Z", now, now, "false", null, null),
            sheets.getValue("Barrels")[1],
        )
        assertEquals(
            listOf("id3", "id2", "2026-09-28T08:10:00Z", "18.5", null, "15.0", null, now, now),
            sheets.getValue("Samples")[1],
        )
    }

    @Test
    fun theExportCountsTheRowsOfEachSheet() = runTest {
        val year = fixture.years.createYear(2026)
        val barrel = fixture.barrels.createBarrel(year.id, BarrelInput(name = "Plum 1", addedAt = Instant.parse("2026-09-28T06:00:00Z")))
        repeat(2) { fixture.samples.createSample(barrel.id, SampleInput(takenAt = Instant.parse("2026-09-28T08:10:00Z"), brix = 15.0)) }

        val summary = ByteArrayOutputStream().use { fixture.xlsxExporter.export(it) }

        assertEquals(ExportSummary(years = 1, barrels = 1, samples = 2), summary)
    }

    @Test
    fun numbersAreNumberCellsAndTimesAreText() = runTest {
        val year = fixture.years.createYear(2026)
        fixture.barrels.createBarrel(year.id, BarrelInput(name = "Plum 1", volumeLiters = 200, addedAt = Instant.parse("2026-09-28T06:00:00Z")))

        val (yearRow, barrelRow) = ReadableWorkbook(ByteArrayInputStream(export())).use { workbook ->
            listOf("Years", "Barrels").map { workbook.findSheet(it).get().read()[1] }
        }

        assertEquals(CellType.NUMBER, yearRow.getCell(1).type)
        assertEquals(CellType.STRING, yearRow.getCell(2).type)
        assertEquals(CellType.NUMBER, barrelRow.getCell(5).type)
    }
}
