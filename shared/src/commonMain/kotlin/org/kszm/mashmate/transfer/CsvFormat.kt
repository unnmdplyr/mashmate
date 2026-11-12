package org.kszm.mashmate.transfer

import org.kszm.mashmate.domain.Barrel
import org.kszm.mashmate.domain.Sample
import org.kszm.mashmate.domain.Year

/**
 * The CSV layout shared by export and import: one file per table, a header row with the field names,
 * comma separated, UTF-8. Times are ISO 8601 in UTC (2026-09-28T08:10:00Z), decimals use a dot,
 * a yes/no value is true or false, and a missing value is an empty field.
 */
internal object CsvFormat {
    const val YEARS_FILE = "years.csv"
    const val BARRELS_FILE = "barrels.csv"
    const val SAMPLES_FILE = "samples.csv"

    val YEAR_COLUMNS = listOf("id", "value", "createdAt", "updatedAt")
    val BARREL_COLUMNS = listOf(
        "id", "yearId", "name", "note", "fruitType", "volumeLiters", "addedAt", "createdAt", "updatedAt",
        "closed", "closedAt", "closedNote",
    )

    /** Barrel columns an import may lack (files from before closing existed): the barrel is then open. */
    val OPTIONAL_BARREL_COLUMNS = setOf("closed", "closedAt", "closedNote")
    val SAMPLE_COLUMNS = listOf(
        "id", "barrelId", "takenAt", "temperatureC", "ph", "brix", "note", "createdAt", "updatedAt",
    )

    fun Year.toRow() = listOf(id, value.toString(), createdAt.toString(), updatedAt.toString())

    fun Barrel.toRow() = listOf(
        id, yearId, name, note.orEmpty(), fruitType.orEmpty(), volumeLiters?.toString().orEmpty(),
        addedAt.toString(), createdAt.toString(), updatedAt.toString(),
        closed.toString(), closedAt?.toString().orEmpty(), closedNote.orEmpty(),
    )

    fun Sample.toRow() = listOf(
        id, barrelId, takenAt.toString(),
        temperatureC?.toString().orEmpty(), ph?.toString().orEmpty(), brix?.toString().orEmpty(), note.orEmpty(),
        createdAt.toString(), updatedAt.toString(),
    )
}
