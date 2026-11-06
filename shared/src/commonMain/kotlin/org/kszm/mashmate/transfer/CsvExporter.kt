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

    suspend fun export(): CsvExport = transactions.read {
        val allYears = years.getAll()
        val allBarrels = barrels.getAll()
        val allSamples = samples.getAll()
        CsvExport(
            CsvFiles(
                years = write(CsvFormat.YEAR_COLUMNS, allYears.map { it.toRow() }),
                barrels = write(CsvFormat.BARREL_COLUMNS, allBarrels.map { it.toRow() }),
                samples = write(CsvFormat.SAMPLE_COLUMNS, allSamples.map { it.toRow() }),
            ),
            ExportSummary(allYears.size, allBarrels.size, allSamples.size),
        )
    }

    private fun write(header: List<String>, rows: List<List<String>>) = writer.writeAll(listOf(header) + rows)
}
