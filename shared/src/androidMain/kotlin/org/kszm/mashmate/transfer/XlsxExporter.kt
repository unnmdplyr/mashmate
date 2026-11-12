package org.kszm.mashmate.transfer

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.dhatim.fastexcel.Workbook
import org.kszm.mashmate.data.BarrelRepository
import org.kszm.mashmate.data.SampleRepository
import org.kszm.mashmate.data.YearRepository
import org.kszm.mashmate.domain.Barrel
import org.kszm.mashmate.domain.Sample
import org.kszm.mashmate.domain.Year
import org.kszm.mashmate.service.TransactionRunner
import java.io.OutputStream

/**
 * Exports all data as one XLSX workbook with the sheets Years, Barrels and Samples.
 *
 * The columns are the same as in the CSV files. Numbers are number cells, so they can be charted and summed
 * in a spreadsheet. Times stay ISO 8601 text in UTC, exactly as in CSV: Excel date cells would round the
 * milliseconds, and the import compares updatedAt to decide which version of a row is newer.
 */
class XlsxExporter(
    private val years: YearRepository,
    private val barrels: BarrelRepository,
    private val samples: SampleRepository,
    private val transactions: TransactionRunner,
) {
    /** Writes the workbook to [out]; the caller opens and closes the stream. */
    suspend fun export(out: OutputStream): ExportSummary {
        val (allYears, allBarrels, allSamples) = transactions.read {
            Triple(years.getAll(), barrels.getAll(), samples.getAll())
        }
        withContext(Dispatchers.IO) {
            val workbook = Workbook(out, "MashMate", "1.0")
            workbook.sheet(YEARS_SHEET, CsvFormat.YEAR_COLUMNS, allYears.map { it.toCells() })
            workbook.sheet(BARRELS_SHEET, CsvFormat.BARREL_COLUMNS, allBarrels.map { it.toCells() })
            workbook.sheet(SAMPLES_SHEET, CsvFormat.SAMPLE_COLUMNS, allSamples.map { it.toCells() })
            workbook.finish()
        }
        return ExportSummary(allYears.size, allBarrels.size, allSamples.size)
    }

    private fun Workbook.sheet(name: String, header: List<String>, rows: List<List<Any?>>) {
        val sheet = newWorksheet(name)
        header.forEachIndexed { column, title ->
            sheet.value(0, column, title)
            sheet.style(0, column).bold().set()
        }
        sheet.freezePane(0, 1)
        rows.forEachIndexed { index, cells ->
            cells.forEachIndexed { column, cell ->
                when (cell) {
                    null -> Unit
                    is Number -> sheet.value(index + 1, column, cell)
                    else -> sheet.value(index + 1, column, cell.toString())
                }
            }
        }
    }

    private fun Year.toCells() = listOf(id, value, createdAt.toString(), updatedAt.toString())

    private fun Barrel.toCells() = listOf(
        id, yearId, name, note, fruitType, volumeLiters, addedAt.toString(), createdAt.toString(), updatedAt.toString(),
        closed.toString(), closedAt?.toString(), closedNote,
    )

    private fun Sample.toCells() = listOf(
        id, barrelId, takenAt.toString(), temperatureC, ph, brix, note, createdAt.toString(), updatedAt.toString(),
    )

    companion object {
        const val YEARS_SHEET = "Years"
        const val BARRELS_SHEET = "Barrels"
        const val SAMPLES_SHEET = "Samples"
    }
}
