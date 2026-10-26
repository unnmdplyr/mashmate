package org.kszm.mashmate.transfer

import com.jsoizo.kotlincsv.csvReader
import com.jsoizo.kotlincsv.exceptions.MalformedCsvException
import org.kszm.mashmate.data.BarrelRepository
import org.kszm.mashmate.data.SampleRepository
import org.kszm.mashmate.data.YearRepository
import org.kszm.mashmate.domain.Barrel
import org.kszm.mashmate.domain.ImportException
import org.kszm.mashmate.domain.ImportProblem
import org.kszm.mashmate.domain.Sample
import org.kszm.mashmate.domain.ValidationError
import org.kszm.mashmate.domain.Year
import org.kszm.mashmate.service.TransactionRunner
import kotlin.time.Instant

/** How many rows of one table were added, changed, or left as they were. */
data class ImportCounts(val added: Int, val updated: Int, val unchanged: Int)

data class ImportSummary(val years: ImportCounts, val barrels: ImportCounts, val samples: ImportCounts)

/**
 * Imports the three CSV files and merges them into the existing data, all or nothing.
 *
 * - A year matches an existing one by id, otherwise by value. Years never change, so a match is left as it is.
 * - A barrel matches by id, otherwise by name within its year (ignoring case). A sample matches by id.
 *   A matched row is overwritten only if the imported one was changed later (newer updatedAt).
 * - Anything without a match is added with its id and timestamps from the file.
 * - Barrels and samples follow their parent: if an imported year or barrel matched an existing one
 *   with a different id, its children are attached to the existing one.
 */
class CsvImporter(
    private val years: YearRepository,
    private val barrels: BarrelRepository,
    private val samples: SampleRepository,
    private val transactions: TransactionRunner,
) {
    private val reader = csvReader { skipEmptyLine = true }

    /** @throws ImportException describing the first problem found; nothing is imported then. */
    suspend fun import(files: CsvFiles): ImportSummary {
        val importedYears = parse(CsvFormat.YEARS_FILE, files.years, CsvFormat.YEAR_COLUMNS) { readYear() }
        val importedBarrels = parse(CsvFormat.BARRELS_FILE, files.barrels, CsvFormat.BARREL_COLUMNS) { readBarrel() }
        val importedSamples = parse(CsvFormat.SAMPLES_FILE, files.samples, CsvFormat.SAMPLE_COLUMNS) { readSample() }

        return transactions.write {
            val yearIds = mutableMapOf<String, String>()
            val barrelIds = mutableMapOf<String, String>()
            ImportSummary(
                years = mergeYears(importedYears, yearIds),
                barrels = mergeBarrels(importedBarrels, yearIds, barrelIds),
                samples = mergeSamples(importedSamples, barrelIds),
            )
        }
    }

    private suspend fun mergeYears(imported: List<Parsed<Year>>, yearIds: MutableMap<String, String>): ImportCounts {
        val counts = Counter()
        for ((_, year) in imported) {
            val existing = years.getById(year.id) ?: years.getByValue(year.value)
            if (existing == null) {
                years.insert(year)
                counts.added++
            } else {
                counts.unchanged++
            }
            yearIds[year.id] = existing?.id ?: year.id
        }
        return counts.result()
    }

    private suspend fun mergeBarrels(
        imported: List<Parsed<Barrel>>,
        yearIds: Map<String, String>,
        barrelIds: MutableMap<String, String>,
    ): ImportCounts {
        val counts = Counter()
        for ((row, importedBarrel) in imported) {
            val yearId = yearIds[importedBarrel.yearId] ?: years.getById(importedBarrel.yearId)?.id
                ?: throw ImportException(CsvFormat.BARRELS_FILE, row, ImportProblem.UnknownReference("yearId", importedBarrel.yearId))
            val barrel = importedBarrel.copy(yearId = yearId)
            val sameName = barrels.getByYear(yearId).firstOrNull { it.name.equals(barrel.name, ignoreCase = true) }
            val existing = barrels.getById(barrel.id) ?: sameName
            when {
                existing == null -> {
                    barrels.insert(barrel)
                    counts.added++
                }
                barrel.updatedAt > existing.updatedAt -> {
                    if (sameName != null && sameName.id != existing.id) {
                        throw ImportException(CsvFormat.BARRELS_FILE, row, ImportProblem.DuplicateBarrelName(barrel.name))
                    }
                    barrels.update(barrel.copy(id = existing.id, createdAt = existing.createdAt))
                    counts.updated++
                }
                else -> counts.unchanged++
            }
            barrelIds[importedBarrel.id] = existing?.id ?: barrel.id
        }
        return counts.result()
    }

    private suspend fun mergeSamples(imported: List<Parsed<Sample>>, barrelIds: Map<String, String>): ImportCounts {
        val counts = Counter()
        for ((row, importedSample) in imported) {
            val barrelId = barrelIds[importedSample.barrelId] ?: barrels.getById(importedSample.barrelId)?.id
                ?: throw ImportException(CsvFormat.SAMPLES_FILE, row, ImportProblem.UnknownReference("barrelId", importedSample.barrelId))
            val sample = importedSample.copy(barrelId = barrelId)
            val existing = samples.getById(sample.id)
            when {
                existing == null -> {
                    samples.insert(sample)
                    counts.added++
                }
                sample.updatedAt > existing.updatedAt -> {
                    samples.update(sample.copy(createdAt = existing.createdAt))
                    counts.updated++
                }
                else -> counts.unchanged++
            }
        }
        return counts.result()
    }

    private fun <T> parse(file: String, text: String, columns: List<String>, read: Row.() -> T): List<Parsed<T>> {
        val table = try {
            reader.readAll(text.removePrefix(BYTE_ORDER_MARK))
        } catch (e: MalformedCsvException) {
            throw ImportException(file, null, ImportProblem.MalformedFile(e.message.orEmpty()))
        }
        val header = table.firstOrNull() ?: throw ImportException(file, null, ImportProblem.MissingColumn(columns.first()))
        val index = columns.associateWith { column ->
            header.indexOf(column).takeIf { it >= 0 } ?: throw ImportException(file, null, ImportProblem.MissingColumn(column))
        }
        return table.drop(1).mapIndexed { i, fields -> Parsed(i + 1, Row(file, i + 1, fields, index).read()) }
    }

    private fun Row.readYear() = validated(
        Year(id = id("id"), value = int("value"), createdAt = instant("createdAt"), updatedAt = instant("updatedAt")),
    ) { it.validate() }

    private fun Row.readBarrel() = validated(
        Barrel(
            id = id("id"),
            yearId = id("yearId"),
            name = text("name").trim(),
            note = optionalText("note"),
            fruitType = optionalText("fruitType"),
            volumeLiters = optionalInt("volumeLiters"),
            addedAt = instant("addedAt"),
            createdAt = instant("createdAt"),
            updatedAt = instant("updatedAt"),
        ),
    ) { it.validate() }

    private fun Row.readSample() = validated(
        Sample(
            id = id("id"),
            barrelId = id("barrelId"),
            takenAt = instant("takenAt"),
            temperatureC = optionalDouble("temperatureC"),
            ph = optionalDouble("ph"),
            brix = optionalDouble("brix"),
            note = optionalText("note"),
            createdAt = instant("createdAt"),
            updatedAt = instant("updatedAt"),
        ),
    ) { it.validate() }

    private data class Parsed<T>(val row: Int, val value: T)

    /** One data row; [number] counts data rows from 1, the header not included. */
    private class Row(val file: String, val number: Int, val fields: List<String>, val index: Map<String, Int>) {
        fun text(column: String) = fields[index.getValue(column)]

        fun optionalText(column: String) = text(column).trim().ifEmpty { null }

        fun id(column: String) = text(column).trim().ifEmpty { invalid(column) }

        fun int(column: String) = text(column).trim().toIntOrNull() ?: invalid(column)

        fun optionalInt(column: String) = optionalText(column)?.let { it.toIntOrNull() ?: invalid(column) }

        fun optionalDouble(column: String) = optionalText(column)?.let { it.toDoubleOrNull() ?: invalid(column) }

        fun instant(column: String) = Instant.parseOrNull(text(column).trim()) ?: invalid(column)

        fun <T> validated(value: T, rules: (T) -> List<ValidationError>): T {
            val errors = rules(value)
            if (errors.isNotEmpty()) throw ImportException(file, number, ImportProblem.InvalidRow(errors))
            return value
        }

        private fun invalid(column: String): Nothing =
            throw ImportException(file, number, ImportProblem.InvalidValue(column, text(column)))
    }

    private class Counter {
        var added = 0
        var updated = 0
        var unchanged = 0
        fun result() = ImportCounts(added, updated, unchanged)
    }

    private companion object {
        // Added by some editors and by Excel when saving as "CSV UTF-8".
        const val BYTE_ORDER_MARK = "﻿"
    }
}
