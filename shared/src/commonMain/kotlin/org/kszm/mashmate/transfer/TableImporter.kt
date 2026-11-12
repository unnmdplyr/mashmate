package org.kszm.mashmate.transfer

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
 * One table read from a file: the header row first, then the data rows, every cell as text and a missing value
 * as an empty string. [source] is the CSV file or XLSX sheet it came from, used in errors.
 */
internal class ImportTable(val source: String, val rows: List<List<String>>)

/**
 * Merges the years, barrels and samples tables into the existing data, all or nothing. The format-specific
 * importers only turn their files into [ImportTable]s; the columns are the ones in [CsvFormat], in any order.
 *
 * - A year matches an existing one by id, otherwise by value. Years never change, so a match is left as it is.
 * - A barrel matches by id, otherwise by name within its year (ignoring case). A sample matches by id.
 *   A matched row is overwritten only if the imported one was changed later (newer updatedAt).
 * - Anything without a match is added with its id and timestamps from the file.
 * - Closed barrels are merged like any other: a newer row may close or reopen a barrel or change its samples,
 *   since the file is the user's own data. The closed columns may be missing; such a barrel is open.
 * - Barrels and samples follow their parent: if an imported year or barrel matched an existing one
 *   with a different id, its children are attached to the existing one.
 */
internal class TableImporter(
    private val years: YearRepository,
    private val barrels: BarrelRepository,
    private val samples: SampleRepository,
    private val transactions: TransactionRunner,
) {
    /** @throws ImportException describing the first problem found; nothing is imported then. */
    suspend fun import(yearsTable: ImportTable, barrelsTable: ImportTable, samplesTable: ImportTable): ImportSummary {
        val importedYears = parse(yearsTable, CsvFormat.YEAR_COLUMNS) { readYear() }
        val importedBarrels = parse(barrelsTable, CsvFormat.BARREL_COLUMNS, CsvFormat.OPTIONAL_BARREL_COLUMNS) { readBarrel() }
        val importedSamples = parse(samplesTable, CsvFormat.SAMPLE_COLUMNS) { readSample() }

        return transactions.write {
            val yearIds = mutableMapOf<String, String>()
            val barrelIds = mutableMapOf<String, String>()
            ImportSummary(
                years = mergeYears(importedYears, yearIds),
                barrels = mergeBarrels(barrelsTable.source, importedBarrels, yearIds, barrelIds),
                samples = mergeSamples(samplesTable.source, importedSamples, barrelIds),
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
        source: String,
        imported: List<Parsed<Barrel>>,
        yearIds: Map<String, String>,
        barrelIds: MutableMap<String, String>,
    ): ImportCounts {
        val counts = Counter()
        for ((row, importedBarrel) in imported) {
            val yearId = yearIds[importedBarrel.yearId] ?: years.getById(importedBarrel.yearId)?.id
                ?: throw ImportException(source, row, ImportProblem.UnknownReference("yearId", importedBarrel.yearId))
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
                        throw ImportException(source, row, ImportProblem.DuplicateBarrelName(barrel.name))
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

    private suspend fun mergeSamples(source: String, imported: List<Parsed<Sample>>, barrelIds: Map<String, String>): ImportCounts {
        val counts = Counter()
        for ((row, importedSample) in imported) {
            val barrelId = barrelIds[importedSample.barrelId] ?: barrels.getById(importedSample.barrelId)?.id
                ?: throw ImportException(source, row, ImportProblem.UnknownReference("barrelId", importedSample.barrelId))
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

    /** [optional] columns may be missing from the header; their cells then read as empty. */
    private fun <T> parse(table: ImportTable, columns: List<String>, optional: Set<String> = emptySet(), read: Row.() -> T): List<Parsed<T>> {
        val header = table.rows.firstOrNull() ?: throw ImportException(table.source, null, ImportProblem.MissingColumn(columns.first()))
        val index = columns.associateWith { column ->
            header.indexOf(column).takeIf { it >= 0 || column in optional }
                ?: throw ImportException(table.source, null, ImportProblem.MissingColumn(column))
        }
        return table.rows.drop(1).mapIndexed { i, fields -> Parsed(i + 1, Row(table.source, i + 1, fields, index).read()) }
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
            closed = optionalBoolean("closed") ?: false,
            closedAt = optionalInstant("closedAt"),
            closedNote = optionalText("closedNote"),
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

    /**
     * One data row; [number] counts data rows from 1, the header not included.
     * A row may be shorter than the header (a spreadsheet leaves out empty cells at the end); missing cells are empty.
     */
    private class Row(val source: String, val number: Int, val fields: List<String>, val index: Map<String, Int>) {
        // A missing optional column has the index -1, so it reads as empty.
        fun text(column: String) = fields.getOrElse(index.getValue(column)) { "" }

        fun optionalText(column: String) = text(column).trim().ifEmpty { null }

        fun id(column: String) = text(column).trim().ifEmpty { invalid(column) }

        fun int(column: String) = text(column).trim().toIntOrNull() ?: invalid(column)

        fun optionalInt(column: String) = optionalText(column)?.let { it.toIntOrNull() ?: invalid(column) }

        fun optionalDouble(column: String) = optionalText(column)?.let { it.toDoubleOrNull() ?: invalid(column) }

        fun instant(column: String) = Instant.parseOrNull(text(column).trim()) ?: invalid(column)

        fun optionalInstant(column: String) = optionalText(column)?.let { Instant.parseOrNull(it) ?: invalid(column) }

        /** true or false in any case; 1 and 0 too, which a spreadsheet stores for a yes/no cell. */
        fun optionalBoolean(column: String) = optionalText(column)?.let {
            when (it.lowercase()) {
                "true", "1" -> true
                "false", "0" -> false
                else -> invalid(column)
            }
        }

        fun <T> validated(value: T, rules: (T) -> List<ValidationError>): T {
            val errors = rules(value)
            if (errors.isNotEmpty()) throw ImportException(source, number, ImportProblem.InvalidRow(errors))
            return value
        }

        private fun invalid(column: String): Nothing =
            throw ImportException(source, number, ImportProblem.InvalidValue(column, text(column)))
    }

    private class Counter {
        var added = 0
        var updated = 0
        var unchanged = 0
        fun result() = ImportCounts(added, updated, unchanged)
    }
}
