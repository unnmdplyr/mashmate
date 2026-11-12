package org.kszm.mashmate.domain

import kotlin.time.Instant

/**
 * A barrel of mash within a year. The name is unique within the year (checked by the storage layer).
 *
 * A [closed] barrel is finished (distilled, thrown away, ...) and read only: the services refuse to change it or its
 * samples until it is reopened. [closedAt] and [closedNote] are kept when it is reopened, so closing it again can
 * offer them.
 */
data class Barrel(
    val id: String,
    val yearId: String,
    val name: String,
    val note: String?,
    val fruitType: String?,
    val volumeLiters: Int?,
    val addedAt: Instant,
    val createdAt: Instant,
    val updatedAt: Instant,
    val closed: Boolean = false,
    val closedAt: Instant? = null,
    val closedNote: String? = null,
) {
    fun validate(): List<ValidationError> = buildList {
        requireText(Field.NAME, name, NAME_MAX_LENGTH)
        note?.let { optionalText(Field.NOTE, it, NOTE_MAX_LENGTH) }
        fruitType?.let { optionalText(Field.FRUIT_TYPE, it, FRUIT_TYPE_MAX_LENGTH) }
        volumeLiters?.let { checkRange(Field.VOLUME_LITERS, it, VOLUME_LITERS_RANGE) }
        if (closed && closedAt == null) add(ValidationError.Required(Field.CLOSED_AT))
        closedNote?.let { optionalText(Field.CLOSED_NOTE, it, CLOSED_NOTE_MAX_LENGTH) }
    }

    companion object {
        const val NAME_MAX_LENGTH = 16
        const val NOTE_MAX_LENGTH = 64
        const val CLOSED_NOTE_MAX_LENGTH = 64
        const val FRUIT_TYPE_MAX_LENGTH = 16
        val VOLUME_LITERS_RANGE = 1..1000
    }
}
