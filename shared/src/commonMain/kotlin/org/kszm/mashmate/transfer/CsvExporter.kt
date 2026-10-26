package org.kszm.mashmate.transfer

import com.jsoizo.kotlincsv.csvWriter
import org.kszm.mashmate.data.BarrelRepository
import org.kszm.mashmate.data.SampleRepository
import org.kszm.mashmate.data.YearRepository
import org.kszm.mashmate.service.TransactionRunner
import org.kszm.mashmate.transfer.CsvFormat.toRow

/** Exports all data as CSV, one file per table. */
class CsvExporter(
    private val years: YearRepository,
    private val barrels: BarrelRepository,
    private val samples: SampleRepository,
    private val transactions: TransactionRunner,
) {
    private val writer = csvWriter()

    suspend fun export(): CsvFiles = transactions.read {
        CsvFiles(
            years = write(CsvFormat.YEAR_COLUMNS, years.getAll().map { it.toRow() }),
            barrels = write(CsvFormat.BARREL_COLUMNS, barrels.getAll().map { it.toRow() }),
            samples = write(CsvFormat.SAMPLE_COLUMNS, samples.getAll().map { it.toRow() }),
        )
    }

    private fun write(header: List<String>, rows: List<List<String>>) = writer.writeAll(listOf(header) + rows)
}
