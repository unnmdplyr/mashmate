package org.kszm.mashmate.transfer

import org.kszm.mashmate.domain.FileAccessException
import org.kszm.mashmate.domain.ImportException

/**
 * Moves all data between the app and files the user picked. A location is the platform's reference to a picked
 * file or folder (a content URI on Android), passed as text so common code does not depend on the platform type.
 *
 * Every function throws [FileAccessException] when a file cannot be read or written; the imports also throw
 * [ImportException] when the content is wrong. Nothing is imported then.
 */
interface DataTransfer {
    /** Writes years.csv, barrels.csv and samples.csv into a new folder named [folderName] inside [parent]. */
    suspend fun exportCsv(parent: String, folderName: String): ExportResult

    /** Writes the XLSX workbook into [file], a file the user has just created. */
    suspend fun exportXlsx(file: String): ExportResult

    /** Imports the three CSV files from among [files], matched by name (see [CsvFiles.of]). */
    suspend fun importCsv(files: List<String>): ImportResult

    suspend fun importXlsx(file: String): ImportResult
}

/** [name] is the written file's or folder's name as the storage shows it, e.g. "mashmate-2026-11-06.xlsx". */
data class ExportResult(val name: String, val summary: ExportSummary)

/** [name] is the imported file's name; null for CSV, which is three files. */
data class ImportResult(val name: String?, val summary: ImportSummary)
