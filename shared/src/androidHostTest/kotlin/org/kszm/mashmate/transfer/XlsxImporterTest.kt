package org.kszm.mashmate.transfer

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dhatim.fastexcel.Workbook
import org.kszm.mashmate.domain.ImportException
import org.kszm.mashmate.domain.ImportProblem
import org.kszm.mashmate.service.BarrelInput
import org.kszm.mashmate.service.SampleInput
import org.kszm.mashmate.service.ServiceFixture
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/** The merge rules are tested with CSV in [CsvImporterTest]; this covers what is specific to reading a workbook. */
class XlsxImporterTest {

    private val source = ServiceFixture()
    private val target = ServiceFixture()
    private val day0 = Instant.parse("2026-09-28T08:10:00Z")

    @AfterTest
    fun tearDown() {
        source.close()
        target.close()
    }

    private suspend fun ServiceFixture.createExampleData() {
        val year = years.createYear(2026)
        val plum = barrels.createBarrel(
            year.id,
            BarrelInput(name = "Plum 1", note = "Bistrica, \"destoned\"", fruitType = "Plum", volumeLiters = 200, addedAt = day0),
        )
        val pear = barrels.createBarrel(year.id, BarrelInput(name = "Körte", addedAt = day0 + 1.days))
        barrels.closeBarrel(pear.id, day0 + 20.days, "Thrown away")
        samples.createSample(plum.id, SampleInput(takenAt = day0, temperatureC = 18.5, ph = 3.62, brix = 18.2, note = "Mash filled"))
        samples.createSample(plum.id, SampleInput(takenAt = day0 + 11.days, note = "Added 5 L water"))
    }

    private suspend fun ServiceFixture.exportXlsx(): ByteArray =
        ByteArrayOutputStream().use { out -> xlsxExporter.export(out); out.toByteArray() }

    private suspend fun ServiceFixture.importXlsx(bytes: ByteArray) = xlsxImporter.import(ByteArrayInputStream(bytes))

    /** A workbook as a user might save it: each sheet's rows of cells, a number as a number cell, null as no cell. */
    private fun workbook(vararg sheets: Pair<String, List<List<Any?>>>): ByteArray = ByteArrayOutputStream().use { out ->
        val workbook = Workbook(out, "Test", "1.0")
        for ((name, rows) in sheets) {
            val sheet = workbook.newWorksheet(name)
            rows.forEachIndexed { r, cells ->
                cells.forEachIndexed { c, cell ->
                    when (cell) {
                        null -> Unit
                        is Number -> sheet.value(r, c, cell)
                        is Boolean -> sheet.value(r, c, cell)
                        else -> sheet.value(r, c, cell.toString())
                    }
                }
            }
        }
        workbook.finish()
        out.toByteArray()
    }

    @Test
    fun exportThenImportIntoAnEmptyAppGivesTheSameData() = runTest {
        source.createExampleData()

        val summary = target.importXlsx(source.exportXlsx())

        assertEquals(ImportSummary(ImportCounts(1, 0, 0), ImportCounts(2, 0, 0), ImportCounts(2, 0, 0)), summary)
        assertEquals(source.csvExporter.export().files, target.csvExporter.export().files)
    }

    @Test
    fun aYesNoCellTypedInASpreadsheetClosesTheBarrel() = runTest {
        val time = "2026-09-28T08:00:00Z"
        val bytes = workbook(
            "Years" to listOf(CsvFormat.YEAR_COLUMNS, listOf("y1", 2026, time, time)),
            "Barrels" to listOf(CsvFormat.BARREL_COLUMNS, listOf("b1", "y1", "Plum 1", null, null, null, time, time, time, true, time, "Distilled")),
            "Samples" to listOf(CsvFormat.SAMPLE_COLUMNS),
        )

        target.importXlsx(bytes)

        assertEquals(true, target.barrels.getBarrel("b1")?.closed)
    }

    @Test
    fun importingTheSameWorkbookAgainChangesNothing() = runTest {
        source.createExampleData()
        val before = source.csvExporter.export().files

        val summary = source.importXlsx(source.exportXlsx())

        assertEquals(ImportSummary(ImportCounts(0, 0, 1), ImportCounts(0, 0, 2), ImportCounts(0, 0, 2)), summary)
        assertEquals(before, source.csvExporter.export().files)
    }

    @Test
    fun aHandMadeWorkbookWithEmptyCellsBlankRowsAndAnExtraSheetIsAccepted() = runTest {
        val time = "2026-09-28T08:00:00Z"
        val bytes = workbook(
            "Notes" to listOf(listOf("Anything the user keeps here")),
            "Years" to listOf(CsvFormat.YEAR_COLUMNS, listOf("y1", 2026, time, time)),
            "Barrels" to listOf(
                CsvFormat.BARREL_COLUMNS,
                emptyList(),
                // No cell at all for the empty fruitType.
                listOf("b1", "y1", "Plum 1", "Dry", null, 60, time, time, time),
            ),
            "Samples" to listOf(
                CsvFormat.SAMPLE_COLUMNS,
                listOf("s1", "b1", time, 18.5, null, 15, null, time, time),
            ),
        )

        val summary = target.importXlsx(bytes)

        assertEquals(ImportSummary(ImportCounts(1, 0, 0), ImportCounts(1, 0, 0), ImportCounts(1, 0, 0)), summary)
        val barrel = target.barrels.observeBarrels("y1").first().single()
        assertEquals(listOf("Plum 1", "Dry", null, 60), listOf(barrel.name, barrel.note, barrel.fruitType, barrel.volumeLiters))
        val sample = target.samples.observeSamples("b1").first().single().sample
        assertEquals(listOf(18.5, null, 15.0), listOf(sample.temperatureC, sample.ph, sample.brix))
    }

    @Test
    fun aMissingSheetIsReported() = runTest {
        val bytes = workbook("Years" to listOf(CsvFormat.YEAR_COLUMNS), "Barrels" to listOf(CsvFormat.BARREL_COLUMNS))

        val error = assertFailsWith<ImportException> { target.importXlsx(bytes) }

        assertEquals("Samples", error.file)
        assertEquals(ImportProblem.MissingSheet("Samples"), error.problem)
    }

    @Test
    fun aProblemIsReportedWithItsSheetAndRow() = runTest {
        val time = "2026-09-28T08:00:00Z"
        val bytes = workbook(
            "Years" to listOf(CsvFormat.YEAR_COLUMNS, listOf("y1", 2026, time, time), listOf("y2", "twenty", time, time)),
            "Barrels" to listOf(CsvFormat.BARREL_COLUMNS),
            "Samples" to listOf(CsvFormat.SAMPLE_COLUMNS),
        )

        val error = assertFailsWith<ImportException> { target.importXlsx(bytes) }

        assertEquals("Years", error.file)
        assertEquals(2, error.row)
        assertEquals(ImportProblem.InvalidValue("value", "twenty"), error.problem)
        assertEquals(emptyList(), target.years.observeYears().first())
    }

    @Test
    fun aFileThatIsNotAWorkbookIsReported() = runTest {
        val error = assertFailsWith<ImportException> { target.importXlsx("id,value\r\n".toByteArray()) }

        assertNull(error.file)
        assertIs<ImportProblem.MalformedFile>(error.problem)
    }
}
