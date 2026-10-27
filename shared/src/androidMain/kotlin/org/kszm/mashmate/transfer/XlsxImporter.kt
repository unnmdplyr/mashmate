package org.kszm.mashmate.transfer

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.dhatim.fastexcel.reader.ExcelReaderException
import org.dhatim.fastexcel.reader.ReadableWorkbook
import org.dhatim.fastexcel.reader.Row
import org.kszm.mashmate.data.BarrelRepository
import org.kszm.mashmate.data.SampleRepository
import org.kszm.mashmate.data.YearRepository
import org.kszm.mashmate.domain.ImportException
import org.kszm.mashmate.domain.ImportProblem
import org.kszm.mashmate.service.TransactionRunner
import org.kszm.mashmate.transfer.XlsxExporter.Companion.BARRELS_SHEET
import org.kszm.mashmate.transfer.XlsxExporter.Companion.SAMPLES_SHEET
import org.kszm.mashmate.transfer.XlsxExporter.Companion.YEARS_SHEET
import java.io.IOException
import java.io.InputStream

/**
 * Imports a workbook with the sheets Years, Barrels and Samples and merges it into the existing data, all or nothing;
 * the rules are in [TableImporter]. Other sheets are ignored, so the user may add their own.
 *
 * Cells are read as the text the file stores, so number cells give "2026" or "18.5" just as CSV does.
 * Empty rows are skipped. FastExcel's reader needs the StAX API, which Android lacks; it comes from stax-api.
 */
class XlsxImporter(
    years: YearRepository,
    barrels: BarrelRepository,
    samples: SampleRepository,
    transactions: TransactionRunner,
) {
    private val tables = TableImporter(years, barrels, samples, transactions)

    /**
     * Reads the workbook from [input]; the caller opens and closes the stream.
     * @throws ImportException describing the first problem found; nothing is imported then.
     */
    suspend fun import(input: InputStream): ImportSummary {
        val (yearsTable, barrelsTable, samplesTable) = withContext(Dispatchers.IO) { read(input) }
        return tables.import(yearsTable, barrelsTable, samplesTable)
    }

    private fun read(input: InputStream): List<ImportTable> = readable(null) {
        ReadableWorkbook(input).use { workbook ->
            listOf(YEARS_SHEET, BARRELS_SHEET, SAMPLES_SHEET).map { name ->
                val sheet = workbook.findSheet(name).orElse(null)
                    ?: throw ImportException(name, null, ImportProblem.MissingSheet(name))
                val rows = readable(name) { sheet.read() }.map { it.texts() }.filter { cells -> cells.any { it.isNotBlank() } }
                ImportTable(name, rows)
            }
        }
    }

    private fun Row.texts() = (0 until cellCount).map { getCellRawValue(it).orElse("") }

    /** Runs [read], reporting a damaged workbook (or [sheet] of it) as [ImportProblem.MalformedFile]. */
    private fun <T> readable(sheet: String?, read: () -> T): T = try {
        read()
    } catch (e: IOException) {
        throw ImportException(sheet, null, ImportProblem.MalformedFile(e.message.orEmpty()))
    } catch (e: ExcelReaderException) {
        throw ImportException(sheet, null, ImportProblem.MalformedFile(e.message.orEmpty()))
    }
}
