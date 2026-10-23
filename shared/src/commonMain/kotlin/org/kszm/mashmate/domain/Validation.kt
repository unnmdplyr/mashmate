package org.kszm.mashmate.domain

enum class Field {
    YEAR,
    NAME, FRUIT_TYPE, VOLUME_LITERS,
    TEMPERATURE_C, PH, BRIX, NOTE,
}

/** A broken domain rule. Typed rather than a message, so the UI can word and translate it. */
sealed interface ValidationError {
    data class Required(val field: Field) : ValidationError
    data class TooLong(val field: Field, val maxLength: Int) : ValidationError
    data class OutOfRange(val field: Field, val min: Double, val max: Double) : ValidationError
    data object NothingMeasured : ValidationError
}

class ValidationException(val errors: List<ValidationError>) :
    IllegalArgumentException("Validation failed: $errors")

/** Throws [ValidationException] when the list is not empty. */
fun List<ValidationError>.throwIfAny() {
    if (isNotEmpty()) throw ValidationException(this)
}

internal fun MutableList<ValidationError>.requireText(field: Field, value: String, maxLength: Int) {
    if (value.isBlank()) add(ValidationError.Required(field))
    else optionalText(field, value, maxLength)
}

internal fun MutableList<ValidationError>.optionalText(field: Field, value: String, maxLength: Int) {
    if (value.length > maxLength) add(ValidationError.TooLong(field, maxLength))
}

// NaN fails the range check as well, since every comparison with NaN is false.
internal fun MutableList<ValidationError>.checkRange(
    field: Field,
    value: Double,
    range: ClosedFloatingPointRange<Double>,
) {
    if (value !in range) add(ValidationError.OutOfRange(field, range.start, range.endInclusive))
}

internal fun MutableList<ValidationError>.checkRange(field: Field, value: Int, range: IntRange) {
    if (value !in range) add(ValidationError.OutOfRange(field, range.first.toDouble(), range.last.toDouble()))
}
