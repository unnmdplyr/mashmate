package org.kszm.mashmate.transfer

import org.kszm.mashmate.domain.ImportException
import org.kszm.mashmate.domain.ImportProblem

/** The content of the three CSV files, for export and import; reading and writing storage is up to the caller. */
data class CsvFiles(val years: String, val barrels: String, val samples: String) {
    /** File name to content, e.g. "years.csv" to its text. */
    fun files(): Map<String, String> = mapOf(
        CsvFormat.YEARS_FILE to years,
        CsvFormat.BARRELS_FILE to barrels,
        CsvFormat.SAMPLES_FILE to samples,
    )

    companion object {
        /**
         * Picks the three files by name, ignoring case, from files the user selected ([named]: file name to content).
         * Other files are ignored.
         * @throws ImportException with [ImportProblem.MissingFile] when one of the three is not there.
         */
        fun of(named: Map<String, String>): CsvFiles {
            val byName = named.mapKeys { it.key.lowercase() }
            fun file(name: String) = byName[name] ?: throw ImportException(name, null, ImportProblem.MissingFile(name))
            return CsvFiles(file(CsvFormat.YEARS_FILE), file(CsvFormat.BARRELS_FILE), file(CsvFormat.SAMPLES_FILE))
        }
    }
}
