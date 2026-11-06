package org.kszm.mashmate.ui.settings

import org.kszm.mashmate.domain.Field
import org.kszm.mashmate.domain.ImportException
import org.kszm.mashmate.domain.ImportProblem
import org.kszm.mashmate.domain.ValidationError
import kotlin.test.Test
import kotlin.test.assertEquals

class ImportErrorTextTest {

    @Test
    fun aRowIsCountedAsASpreadsheetShowsIt() {
        val error = ImportException("samples.csv", 7, ImportProblem.InvalidRow(listOf(ValidationError.OutOfRange(Field.PH, 0.0, 14.0))))

        assertEquals(ImportErrorText("samples.csv · row 8", "pH is outside 0–14."), ImportErrorText.of(error))
    }

    @Test
    fun anXlsxSourceIsNamedAsASheet() {
        val error = ImportException("Barrels", 1, ImportProblem.InvalidValue("volumeLiters", "big"))

        assertEquals(
            ImportErrorText("Barrels sheet · row 2", "“big” is not a valid value for “volumeLiters”."),
            ImportErrorText.of(error),
        )
    }

    @Test
    fun aProblemOfTheWholeFileHasNoRow() {
        assertEquals("Samples sheet", ImportErrorText.of(ImportException("Samples", null, ImportProblem.MissingSheet("Samples"))).where)
        assertEquals(null, ImportErrorText.of(ImportException(null, null, ImportProblem.MalformedFile("zip"))).where)
    }

    @Test
    fun everyBrokenRuleOfARowIsListed() {
        val problem = ImportProblem.InvalidRow(listOf(ValidationError.Required(Field.NAME), ValidationError.TooLong(Field.NOTE, 64)))

        assertEquals(
            "The name is required. The note is longer than 64 characters.",
            ImportErrorText.of(ImportException("barrels.csv", 3, problem)).what,
        )
    }
}
