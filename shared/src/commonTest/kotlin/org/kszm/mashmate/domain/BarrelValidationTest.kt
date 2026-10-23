package org.kszm.mashmate.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class BarrelValidationTest {

    private val now = Instant.parse("2026-09-28T08:00:00Z")
    private val valid = Barrel(
        id = "b1", yearId = "y1", name = "Plum 1", note = "Bistrica plums",
        fruitType = "Plum", volumeLiters = 200, addedAt = now, createdAt = now, updatedAt = now,
    )

    @Test
    fun validBarrelHasNoErrors() {
        assertEquals(emptyList(), valid.validate())
    }

    @Test
    fun optionalFieldsMayBeMissing() {
        assertEquals(emptyList(), valid.copy(note = null, fruitType = null, volumeLiters = null).validate())
    }

    @Test
    fun nameIsRequired() {
        assertEquals(listOf(ValidationError.Required(Field.NAME)), valid.copy(name = "  ").validate())
    }

    @Test
    fun textLengthsAreLimited() {
        assertEquals(
            emptyList(),
            valid.copy(name = "x".repeat(16), note = "x".repeat(64), fruitType = "x".repeat(16)).validate(),
        )
        assertEquals(
            listOf(
                ValidationError.TooLong(Field.NAME, 16),
                ValidationError.TooLong(Field.NOTE, 64),
                ValidationError.TooLong(Field.FRUIT_TYPE, 16),
            ),
            valid.copy(name = "x".repeat(17), note = "x".repeat(65), fruitType = "x".repeat(17)).validate(),
        )
    }

    @Test
    fun volumeMustBeBetween1And1000() {
        assertEquals(emptyList(), valid.copy(volumeLiters = 1).validate())
        assertEquals(emptyList(), valid.copy(volumeLiters = 1000).validate())
        val outOfRange = listOf(ValidationError.OutOfRange(Field.VOLUME_LITERS, 1.0, 1000.0))
        assertEquals(outOfRange, valid.copy(volumeLiters = 0).validate())
        assertEquals(outOfRange, valid.copy(volumeLiters = 1001).validate())
    }
}
