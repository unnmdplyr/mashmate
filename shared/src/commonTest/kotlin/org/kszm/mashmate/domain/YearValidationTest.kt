package org.kszm.mashmate.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class YearValidationTest {

    private val now = Instant.parse("2026-01-01T00:00:00Z")
    private fun year(value: Int) = Year(id = "y1", value = value, createdAt = now, updatedAt = now)

    @Test
    fun yearsFrom1970To2100AreValid() {
        assertEquals(emptyList(), year(1970).validate())
        assertEquals(emptyList(), year(2026).validate())
        assertEquals(emptyList(), year(2100).validate())
    }

    @Test
    fun yearsOutsideTheRangeAreRejected() {
        val outOfRange = listOf(ValidationError.OutOfRange(Field.YEAR, 1970.0, 2100.0))
        assertEquals(outOfRange, year(1969).validate())
        assertEquals(outOfRange, year(2101).validate())
    }
}
