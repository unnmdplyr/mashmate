package org.kszm.mashmate.ui.settings

import org.kszm.mashmate.domain.Field
import org.kszm.mashmate.domain.ImportException
import org.kszm.mashmate.domain.ImportProblem
import org.kszm.mashmate.domain.ValidationError
import org.kszm.mashmate.ui.format.Formats

/** An import error in words: [where] it is (null if the whole file) and [what] is wrong. */
data class ImportErrorText(val where: String?, val what: String) {
    companion object {
        fun of(error: ImportException): ImportErrorText = ImportErrorText(where(error), what(error.problem))

        /**
         * "samples.csv · row 8" or "Samples sheet · row 8". The row is counted as a spreadsheet shows it,
         * the header being row 1, so the user finds it by its number.
         */
        private fun where(error: ImportException): String? {
            val file = error.file ?: return null
            val source = if (file.endsWith(".csv")) file else "$file sheet"
            return error.row?.let { "$source · row ${it + 1}" } ?: source
        }

        private fun what(problem: ImportProblem): String = when (problem) {
            is ImportProblem.MalformedFile -> "The file is damaged or not in the expected format."
            is ImportProblem.MissingFile -> "${problem.file} was not among the selected files. Select all three CSV files at once."
            is ImportProblem.MissingSheet -> "The workbook has no “${problem.sheet}” sheet."
            is ImportProblem.MissingColumn -> "The “${problem.column}” column is missing."
            is ImportProblem.InvalidValue -> "“${problem.value}” is not a valid value for “${problem.column}”."
            is ImportProblem.InvalidRow -> problem.errors.joinToString(" ") { it.text() }
            is ImportProblem.UnknownReference ->
                "“${problem.column}” refers to ${problem.id}, which is neither in the file nor on this phone."
            is ImportProblem.DuplicateBarrelName -> "Another barrel of the year is already called “${problem.name}”."
        }

        private fun ValidationError.text(): String = when (this) {
            is ValidationError.Required -> "${field.label()} is required."
            is ValidationError.TooLong -> "${field.label()} is longer than $maxLength characters."
            is ValidationError.OutOfRange -> "${field.label()} is outside ${Formats.editable(min)}–${Formats.editable(max)}."
            ValidationError.NothingMeasured -> "A sample needs at least one value or a note."
        }

        private fun Field.label(): String = when (this) {
            Field.YEAR -> "The year"
            Field.NAME -> "The name"
            Field.FRUIT_TYPE -> "The fruit type"
            Field.VOLUME_LITERS -> "The volume"
            Field.CLOSED_AT -> "The closing date"
            Field.CLOSED_NOTE -> "The closing note"
            Field.TEMPERATURE_C -> "The temperature"
            Field.PH -> "pH"
            Field.BRIX -> "The sugar (Brix)"
            Field.NOTE -> "The note"
        }
    }
}
