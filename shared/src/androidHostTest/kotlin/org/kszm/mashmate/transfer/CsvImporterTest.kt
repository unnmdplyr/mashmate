package org.kszm.mashmate.transfer

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.kszm.mashmate.domain.Field
import org.kszm.mashmate.domain.ImportException
import org.kszm.mashmate.domain.ImportProblem
import org.kszm.mashmate.domain.ValidationError
import org.kszm.mashmate.service.BarrelInput
import org.kszm.mashmate.service.SampleInput
import org.kszm.mashmate.service.ServiceFixture
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class CsvImporterTest {

    private val source = ServiceFixture()
    private val target = ServiceFixture()
    private val day0 = Instant.parse("2026-09-28T08:10:00Z")

    @AfterTest
    fun tearDown() {
        source.close()
        target.close()
    }

    /** One year with two barrels; the plum has two samples, one of them note-only. */
    private suspend fun ServiceFixture.createExampleData() {
        val year = years.createYear(2026)
        val plum = barrels.createBarrel(
            year.id,
            BarrelInput(name = "Plum 1", note = "Bistrica, \"destoned\"", fruitType = "Plum", volumeLiters = 200, addedAt = day0),
        )
        barrels.createBarrel(year.id, BarrelInput(name = "Körte", addedAt = day0 + 1.days))
        samples.createSample(plum.id, SampleInput(takenAt = day0, temperatureC = 18.5, ph = 3.62, brix = 18.2, note = "Mash filled"))
        samples.createSample(plum.id, SampleInput(takenAt = day0 + 11.days, note = "Added 5 L water"))
    }

    @Test
    fun exportThenImportIntoAnEmptyAppGivesTheSameData() = runTest {
        source.createExampleData()
        val exported = source.csvExporter.export().files

        val summary = target.csvImporter.import(exported)

        assertEquals(ImportSummary(ImportCounts(1, 0, 0), ImportCounts(2, 0, 0), ImportCounts(2, 0, 0)), summary)
        assertEquals(exported, target.csvExporter.export().files)
    }

    @Test
    fun importingTheSameFilesAgainChangesNothing() = runTest {
        source.createExampleData()
        val exported = source.csvExporter.export().files

        val summary = source.csvImporter.import(exported)

        assertEquals(ImportSummary(ImportCounts(0, 0, 1), ImportCounts(0, 0, 2), ImportCounts(0, 0, 2)), summary)
        assertEquals(exported, source.csvExporter.export().files)
    }

    @Test
    fun theNewerVersionOfARowWins() = runTest {
        source.createExampleData()
        target.csvImporter.import(source.csvExporter.export().files)
        val sourcePlum = source.barrelNamed("Plum 1")
        val targetPear = target.barrelNamed("Körte")

        // Edited later in the source: the import must take it over.
        source.clock.now += 1.hours
        source.barrels.updateBarrel(sourcePlum.id, BarrelInput(name = "Plum 1", note = "Edited in source", addedAt = day0))
        // Edited later in the target: the import must keep it.
        target.clock.now += 2.hours
        target.barrels.updateBarrel(targetPear.id, BarrelInput(name = "Körte", note = "Edited in target", addedAt = day0 + 1.days))

        val summary = target.csvImporter.import(source.csvExporter.export().files)

        assertEquals(ImportCounts(0, 1, 1), summary.barrels)
        assertEquals("Edited in source", target.barrelNamed("Plum 1").note)
        assertEquals("Edited in target", target.barrelNamed("Körte").note)
    }

    @Test
    fun anExistingYearAndBarrelNameAreMergedIntoInsteadOfDuplicated() = runTest {
        source.createExampleData()
        // The target created the same year and barrel on its own, so with different ids.
        val year = target.years.createYear(2026)
        val plum = target.barrels.createBarrel(year.id, BarrelInput(name = "PLUM 1", addedAt = day0))

        val summary = target.csvImporter.import(source.csvExporter.export().files)

        assertEquals(ImportCounts(0, 0, 1), summary.years)
        assertEquals(ImportCounts(1, 0, 1), summary.barrels)
        assertEquals(listOf(year), target.years.observeYears().first())
        assertEquals(listOf("PLUM 1", "Körte"), target.barrels.observeBarrels(year.id).first().map { it.name })
        // The imported samples belong to the target's own barrel.
        assertEquals(2, target.samples.observeSamples(plum.id).first().size)
    }

    @Test
    fun aByteOrderMarkAndReorderedColumnsAreAccepted() = runTest {
        val summary = target.csvImporter.import(
            CsvFiles(
                years = "﻿value,id,updatedAt,createdAt\r\n2026,y1,2026-01-01T00:00:00Z,2026-01-01T00:00:00Z\r\n",
                barrels = HEADER_BARRELS,
                samples = HEADER_SAMPLES,
            ),
        )

        assertEquals(ImportCounts(1, 0, 0), summary.years)
        assertEquals(2026, target.years.getYear("y1")?.value)
    }

    @Test
    fun aClosedBarrelKeepsItsClosingThroughExportAndImport() = runTest {
        source.createExampleData()
        val plum = source.barrelNamed("Plum 1")
        source.barrels.closeBarrel(plum.id, day0 + 20.days, "Distilled")
        val exported = source.csvExporter.export().files

        target.csvImporter.import(exported)

        val imported = target.barrelNamed("Plum 1")
        assertEquals(listOf(true, day0 + 20.days, "Distilled"), with(imported) { listOf(closed, closedAt, closedNote) })
        assertEquals(exported, target.csvExporter.export().files)
    }

    @Test
    fun filesWithoutTheClosingColumnsGiveOpenBarrels() = runTest {
        val barrels = HEADER_BARRELS + "b1,y1,Plum 1,,,,2026-09-28T08:00:00Z,2026-09-28T08:00:00Z,2026-09-28T08:00:00Z\r\n"

        target.csvImporter.import(CsvFiles(YEAR_2026, barrels, HEADER_SAMPLES))

        val barrel = target.barrels.getBarrel("b1")
        assertEquals(listOf(false, null, null), listOf(barrel?.closed, barrel?.closedAt, barrel?.closedNote))
    }

    @Test
    fun anImportMayReopenAClosedBarrelAndChangeItsSamples() = runTest {
        source.createExampleData()
        target.csvImporter.import(source.csvExporter.export().files)
        val targetPlum = target.barrelNamed("Plum 1")
        target.barrels.closeBarrel(targetPlum.id, day0 + 20.days, "Distilled")
        // Later, the source (still open) changes a sample of the same barrel.
        source.clock.now += 1.hours
        val sourcePlum = source.barrelNamed("Plum 1")
        source.barrels.updateBarrel(sourcePlum.id, BarrelInput(name = "Plum 1", addedAt = day0))
        val sample = source.samples.observeSamples(sourcePlum.id).first().first().sample
        source.samples.updateSample(sample.id, SampleInput(takenAt = day0, brix = 17.0))

        target.csvImporter.import(source.csvExporter.export().files)

        assertEquals(false, target.barrelNamed("Plum 1").closed)
        assertEquals(17.0, target.samples.getSample(sample.id)?.brix)
    }

    @Test
    fun aClosedValueOtherThanTrueOrFalseIsReported() = runTest {
        val barrels = BARREL_COLUMNS_LINE + "b1,y1,Plum 1,,,,2026-09-28T08:00:00Z,2026-09-28T08:00:00Z,2026-09-28T08:00:00Z,yes,,\r\n"

        val error = assertFailsWith<ImportException> { target.csvImporter.import(CsvFiles(YEAR_2026, barrels, HEADER_SAMPLES)) }

        assertEquals(ImportProblem.InvalidValue("closed", "yes"), error.problem)
        assertEquals(1, error.row)
    }

    @Test
    fun aMissingColumnIsReported() = runTest {
        val error = assertFailsWith<ImportException> {
            target.csvImporter.import(CsvFiles("id,value,createdAt\r\n", HEADER_BARRELS, HEADER_SAMPLES))
        }

        assertEquals(CsvFormat.YEARS_FILE, error.file)
        assertEquals(ImportProblem.MissingColumn("updatedAt"), error.problem)
    }

    @Test
    fun anUnreadableValueIsReportedWithItsRow() = runTest {
        val years = "$HEADER_YEARS" +
            "y1,2026,2026-01-01T00:00:00Z,2026-01-01T00:00:00Z\r\n" +
            "y2,twenty,2026-01-01T00:00:00Z,2026-01-01T00:00:00Z\r\n"

        val error = assertFailsWith<ImportException> { target.csvImporter.import(CsvFiles(years, HEADER_BARRELS, HEADER_SAMPLES)) }

        assertEquals(2, error.row)
        assertEquals(ImportProblem.InvalidValue("value", "twenty"), error.problem)
    }

    @Test
    fun aRowBreakingADomainRuleIsReported() = runTest {
        val years = "$HEADER_YEARS" + "y1,1969,2026-01-01T00:00:00Z,2026-01-01T00:00:00Z\r\n"

        val error = assertFailsWith<ImportException> { target.csvImporter.import(CsvFiles(years, HEADER_BARRELS, HEADER_SAMPLES)) }

        assertEquals(ImportProblem.InvalidRow(listOf(ValidationError.OutOfRange(Field.YEAR, 1970.0, 2100.0))), error.problem)
    }

    @Test
    fun aBrokenCsvFileIsReported() = runTest {
        val years = "$HEADER_YEARS" + "y1,2026\r\n"

        val error = assertFailsWith<ImportException> { target.csvImporter.import(CsvFiles(years, HEADER_BARRELS, HEADER_SAMPLES)) }

        assertIs<ImportProblem.MalformedFile>(error.problem)
    }

    @Test
    fun aProblemInALaterFileImportsNothingAtAll() = runTest {
        source.createExampleData()
        val exported = source.csvExporter.export().files
        val samples = exported.samples + "s9,no-such-barrel,2026-10-01T08:00:00Z,,,,Lost,2026-10-01T08:00:00Z,2026-10-01T08:00:00Z\r\n"

        val error = assertFailsWith<ImportException> { target.csvImporter.import(exported.copy(samples = samples)) }

        assertEquals(CsvFormat.SAMPLES_FILE, error.file)
        assertEquals(3, error.row)
        assertEquals(ImportProblem.UnknownReference("barrelId", "no-such-barrel"), error.problem)
        assertEquals(emptyList(), target.years.observeYears().first())
    }

    private suspend fun ServiceFixture.barrelNamed(name: String) =
        barrels.observeBarrels(years.observeYears().first().single().id).first().single { it.name == name }

    private companion object {
        const val HEADER_YEARS = "id,value,createdAt,updatedAt\r\n"
        const val HEADER_BARRELS = "id,yearId,name,note,fruitType,volumeLiters,addedAt,createdAt,updatedAt\r\n"
        const val HEADER_SAMPLES = "id,barrelId,takenAt,temperatureC,ph,brix,note,createdAt,updatedAt\r\n"
        const val BARREL_COLUMNS_LINE =
            "id,yearId,name,note,fruitType,volumeLiters,addedAt,createdAt,updatedAt,closed,closedAt,closedNote\r\n"
        const val YEAR_2026 = HEADER_YEARS + "y1,2026,2026-01-01T00:00:00Z,2026-01-01T00:00:00Z\r\n"
    }
}
