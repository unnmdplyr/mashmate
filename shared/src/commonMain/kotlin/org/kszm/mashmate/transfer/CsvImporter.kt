package org.kszm.mashmate.transfer

import com.jsoizo.kotlincsv.csvReader
import com.jsoizo.kotlincsv.exceptions.MalformedCsvException
import org.kszm.mashmate.data.BarrelRepository
import org.kszm.mashmate.data.SampleRepository
import org.kszm.mashmate.data.YearRepository
import org.kszm.mashmate.domain.ImportException
import org.kszm.mashmate.domain.ImportProblem
import org.kszm.mashmate.service.TransactionRunner

/** Imports the three CSV files and merges them into the existing data, all or nothing; the rules are in [TableImporter]. */
class CsvImporter(
    years: YearRepository,
    barrels: BarrelRepository,
    samples: SampleRepository,
    transactions: TransactionRunner,
) {
    private val reader = csvReader { skipEmptyLine = true }
    private val tables = TableImporter(years, barrels, samples, transactions)

    /** @throws ImportException describing the first problem found; nothing is imported then. */
    suspend fun import(files: CsvFiles): ImportSummary = tables.import(
        read(CsvFormat.YEARS_FILE, files.years),
        read(CsvFormat.BARRELS_FILE, files.barrels),
        read(CsvFormat.SAMPLES_FILE, files.samples),
    )

    private fun read(file: String, text: String): ImportTable {
        val rows = try {
            reader.readAll(text.removePrefix(BYTE_ORDER_MARK))
        } catch (e: MalformedCsvException) {
            throw ImportException(file, null, ImportProblem.MalformedFile(e.message.orEmpty()))
        }
        return ImportTable(file, rows)
    }

    private companion object {
        // Added by some editors and by Excel when saving as "CSV UTF-8".
        const val BYTE_ORDER_MARK = "﻿"
    }
}
