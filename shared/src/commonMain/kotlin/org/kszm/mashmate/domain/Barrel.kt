package org.kszm.mashmate.domain

import kotlin.time.Instant

/** A barrel of mash within a year. The name is unique within the year (checked by the storage layer). */
data class Barrel(
    val id: String,
    val yearId: String,
    val name: String,
    val description: String,
    val fruitType: String?,
    val volumeLiters: Int?,
    val addedAt: Instant,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    fun validate(): List<ValidationError> = buildList {
        requireText(Field.NAME, name, NAME_MAX_LENGTH)
        requireText(Field.DESCRIPTION, description, DESCRIPTION_MAX_LENGTH)
        fruitType?.let { optionalText(Field.FRUIT_TYPE, it, FRUIT_TYPE_MAX_LENGTH) }
        volumeLiters?.let { checkRange(Field.VOLUME_LITERS, it.toDouble(), VOLUME_LITERS_RANGE) }
    }

    companion object {
        const val NAME_MAX_LENGTH = 16
        const val DESCRIPTION_MAX_LENGTH = 64
        const val FRUIT_TYPE_MAX_LENGTH = 16
        val VOLUME_LITERS_RANGE = 1.0..1000.0
    }
}
