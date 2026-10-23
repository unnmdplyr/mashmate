package org.kszm.mashmate.domain

import kotlin.time.Instant

/** One sampling of a barrel. Every measurement is optional, but at least one value or a note is required. */
data class Sample(
    val id: String,
    val barrelId: String,
    val takenAt: Instant,
    val temperatureC: Double?,
    val ph: Double?,
    val brix: Double?,
    val note: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    fun validate(): List<ValidationError> = buildList {
        temperatureC?.let { checkRange(Field.TEMPERATURE_C, it, TEMPERATURE_C_RANGE) }
        ph?.let { checkRange(Field.PH, it, PH_RANGE) }
        brix?.let { checkRange(Field.BRIX, it, BRIX_RANGE) }
        note?.let { optionalText(Field.NOTE, it, NOTE_MAX_LENGTH) }
        if (temperatureC == null && ph == null && brix == null && note.isNullOrBlank()) {
            add(ValidationError.NothingMeasured)
        }
    }

    companion object {
        const val NOTE_MAX_LENGTH = 64
        val TEMPERATURE_C_RANGE = -10.0..50.0
        val PH_RANGE = 0.0..14.0
        val BRIX_RANGE = 0.0..40.0
    }
}
