package org.kszm.mashmate.domain

import kotlin.time.Instant

/** A production year. Only created and deleted, never updated. */
data class Year(
    val id: String,
    val value: Int,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    fun validate(): List<ValidationError> = buildList {
        checkRange(Field.YEAR, value, VALUE_RANGE)
    }

    companion object {
        val VALUE_RANGE = 1970..2100
    }
}
