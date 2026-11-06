package org.kszm.mashmate.transfer

import org.kszm.mashmate.domain.ImportException
import org.kszm.mashmate.domain.ImportProblem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CsvFilesTest {

    @Test
    fun theThreeFilesAreFoundByNameIgnoringCaseAndOtherFiles() {
        val files = CsvFiles.of(
            mapOf("Samples.CSV" to "s", "notes.txt" to "x", "years.csv" to "y", "barrels.csv" to "b"),
        )

        assertEquals(CsvFiles(years = "y", barrels = "b", samples = "s"), files)
    }

    @Test
    fun aMissingFileIsNamed() {
        val error = assertFailsWith<ImportException> { CsvFiles.of(mapOf("years.csv" to "y", "samples.csv" to "s")) }

        assertEquals("barrels.csv", error.file)
        assertEquals(ImportProblem.MissingFile("barrels.csv"), error.problem)
    }
}
