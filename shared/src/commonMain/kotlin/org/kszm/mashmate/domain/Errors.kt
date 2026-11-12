package org.kszm.mashmate.domain

/** Every error the backend reports on purpose. Typed, so the UI can word and translate it. */
sealed class MashMateException(message: String, cause: Throwable? = null) : Exception(message, cause)

class ValidationException(val errors: List<ValidationError>) :
    MashMateException("Validation failed: $errors")

enum class EntityKind { YEAR, BARREL, SAMPLE }

class NotFoundException(val kind: EntityKind, val id: String) :
    MashMateException("$kind not found: $id")

class DuplicateYearException(val value: Int) :
    MashMateException("Year already exists: $value")

/** The barrel is closed, so it and its samples cannot be changed until it is reopened. */
class BarrelClosedException(val barrelId: String) :
    MashMateException("Barrel is closed: $barrelId")

class DuplicateBarrelNameException(val yearId: String, val name: String) :
    MashMateException("Barrel name already used in the year: $name")

/**
 * Why an import was rejected. Nothing is imported when this is thrown.
 * [file] is the CSV file or XLSX sheet the problem is in, or null when the whole XLSX workbook is unreadable.
 */
class ImportException(val file: String?, val row: Int?, val problem: ImportProblem) :
    MashMateException("Import failed${file?.let { " in $it" }.orEmpty()}${row?.let { " row $it" }.orEmpty()}: $problem")

/**
 * A picked file or folder could not be read ([writing] false) or written. Nothing is imported when reading fails;
 * an export that fails may have left an incomplete file behind.
 */
class FileAccessException(val writing: Boolean, cause: Throwable? = null) :
    MashMateException(if (writing) "Could not write the file" else "Could not read the file", cause)

sealed interface ImportProblem {
    /** Not readable as CSV or XLSX, e.g. a CSV row with a different number of fields or a damaged workbook. */
    data class MalformedFile(val detail: String) : ImportProblem
    /** One of the three CSV files was not among the files picked for an import. */
    data class MissingFile(val file: String) : ImportProblem
    /** The XLSX workbook has no sheet with this name. */
    data class MissingSheet(val sheet: String) : ImportProblem
    data class MissingColumn(val column: String) : ImportProblem
    /** A value that cannot be read, e.g. text in a number column or a badly formatted time. */
    data class InvalidValue(val column: String, val value: String) : ImportProblem
    /** The row is readable but breaks a domain rule. */
    data class InvalidRow(val errors: List<ValidationError>) : ImportProblem
    /** A barrel's year or a sample's barrel exists neither in the file nor in the app. */
    data class UnknownReference(val column: String, val id: String) : ImportProblem
    /** An imported change would give a barrel a name another barrel of the year already has. */
    data class DuplicateBarrelName(val name: String) : ImportProblem
}
