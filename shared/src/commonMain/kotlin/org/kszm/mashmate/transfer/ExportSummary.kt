package org.kszm.mashmate.transfer

/** How many rows of each table an export wrote. */
data class ExportSummary(val years: Int, val barrels: Int, val samples: Int)

/** The CSV files of an export and what they hold. */
data class CsvExport(val files: CsvFiles, val summary: ExportSummary)
