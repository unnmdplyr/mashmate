package org.kszm.mashmate.transfer

/** The content of the three CSV files, for export and import; reading and writing storage is up to the caller. */
data class CsvFiles(val years: String, val barrels: String, val samples: String) {
    /** File name to content, e.g. "years.csv" to its text. */
    fun files(): Map<String, String> = mapOf(
        CsvFormat.YEARS_FILE to years,
        CsvFormat.BARRELS_FILE to barrels,
        CsvFormat.SAMPLES_FILE to samples,
    )
}
