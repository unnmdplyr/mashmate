package org.kszm.mashmate.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Instant

class SampleValidationTest {

    private val now = Instant.parse("2026-10-18T08:40:00Z")
    private val empty = Sample(
        id = "s1", barrelId = "b1", takenAt = now,
        temperatureC = null, ph = null, brix = null, note = null,
        createdAt = now, updatedAt = now,
    )

    @Test
    fun anySingleValueIsEnough() {
        assertEquals(emptyList(), empty.copy(temperatureC = 17.2).validate())
        assertEquals(emptyList(), empty.copy(ph = 3.36).validate())
        assertEquals(emptyList(), empty.copy(brix = 4.9).validate())
        assertEquals(emptyList(), empty.copy(note = "Stirred").validate())
    }

    @Test
    fun emptySampleIsRejected() {
        assertEquals(listOf(ValidationError.NothingMeasured), empty.validate())
        assertEquals(listOf(ValidationError.NothingMeasured), empty.copy(note = "   ").validate())
    }

    @Test
    fun rangeLimitsAreInclusive() {
        assertEquals(emptyList(), empty.copy(temperatureC = -10.0, ph = 0.0, brix = 0.0).validate())
        assertEquals(emptyList(), empty.copy(temperatureC = 50.0, ph = 14.0, brix = 40.0).validate())
    }

    @Test
    fun valuesOutsideTheRangesAreRejected() {
        assertEquals(
            listOf(
                ValidationError.OutOfRange(Field.TEMPERATURE_C, Sample.TEMPERATURE_C_RANGE),
                ValidationError.OutOfRange(Field.PH, Sample.PH_RANGE),
                ValidationError.OutOfRange(Field.BRIX, Sample.BRIX_RANGE),
            ),
            empty.copy(temperatureC = 50.1, ph = -0.1, brix = 40.5).validate(),
        )
    }

    @Test
    fun notANumberIsRejected() {
        assertEquals(
            listOf(ValidationError.OutOfRange(Field.BRIX, Sample.BRIX_RANGE)),
            empty.copy(brix = Double.NaN).validate(),
        )
    }

    @Test
    fun noteIsLimitedTo64Characters() {
        assertEquals(emptyList(), empty.copy(note = "x".repeat(64)).validate())
        assertEquals(listOf(ValidationError.TooLong(Field.NOTE, 64)), empty.copy(note = "x".repeat(65)).validate())
    }

    @Test
    fun throwIfAnyReportsAllErrors() {
        val errors = empty.copy(ph = 15.0, note = "x".repeat(65)).validate()
        val exception = assertFailsWith<ValidationException> { errors.throwIfAny() }
        assertEquals(errors, exception.errors)
    }
}
