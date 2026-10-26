package org.kszm.mashmate.transfer

import com.jsoizo.kotlincsv.csvWriter
import org.kszm.mashmate.data.BarrelRepository
import org.kszm.mashmate.data.SampleRepository
import org.kszm.mashmate.data.YearRepository
import org.kszm.mashmate.service.TransactionRunner
import org.kszm.mashmate.transfer.CsvFormat.toRow

/** The content of the three CSV files; writing them to storage is up to the caller. */
data class CsvExport(val years: String, val barrels: String, val samples: String) {
    /** File name to content, e.g. "years.csv" to its text. */
    fun files(): Map<String, String> = mapOf(
        CsvFormat.YEARS_FILE to years,
        CsvFormat.BARRELS_FILE to barrels,
        CsvFormat.SAMPLES_FILE to samples,
    )
}

/** Exports all data as CSV, one file per table. */
class CsvExporter(
    private val years: YearRepository,
    private val barrels: BarrelRepository,
    private val samples: SampleRepository,
    private val transactions: TransactionRunner,
) {
    private val writer = csvWriter()

    suspend fun export(): CsvExport = transactions.read {
        CsvExport(
            years = write(CsvFormat.YEAR_COLUMNS, years.getAll().map { it.toRow() }),
            barrels = write(CsvFormat.BARREL_COLUMNS, barrels.getAll().map { it.toRow() }),
            samples = write(CsvFormat.SAMPLE_COLUMNS, samples.getAll().map { it.toRow() }),
        )
    }

    private fun write(header: List<String>, rows: List<List<String>>) = writer.writeAll(listOf(header) + rows)
}
