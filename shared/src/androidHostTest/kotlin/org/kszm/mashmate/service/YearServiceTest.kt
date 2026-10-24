package org.kszm.mashmate.service

import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.kszm.mashmate.domain.DuplicateYearException
import org.kszm.mashmate.domain.EntityKind
import org.kszm.mashmate.domain.Field
import org.kszm.mashmate.domain.NotFoundException
import org.kszm.mashmate.domain.ValidationError
import org.kszm.mashmate.domain.ValidationException
import org.kszm.mashmate.domain.Year
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class YearServiceTest {

    private val fixture = ServiceFixture()
    private val service = fixture.years

    @AfterTest
    fun tearDown() = fixture.close()

    @Test
    fun createYearSetsIdAndTimestamps() = runTest {
        val year = service.createYear(2026)

        val now = fixture.clock.now
        assertEquals(Year("id1", 2026, now, now), year)
        assertEquals(year, service.getYear("id1"))
    }

    @Test
    fun yearsAreListedNewestFirst() = runTest {
        service.createYear(2024)
        service.createYear(2026)

        service.observeYears().test {
            assertEquals(listOf(2026, 2024), awaitItem().map { it.value })
        }
    }

    @Test
    fun anyYearFrom1970To2100IsAccepted() = runTest {
        service.createYear(1970)
        service.createYear(2100)

        val error = assertFailsWith<ValidationException> { service.createYear(1969) }
        assertEquals(listOf(ValidationError.OutOfRange(Field.YEAR, 1970.0, 2100.0)), error.errors)
    }

    @Test
    fun aYearCanExistOnlyOnce() = runTest {
        service.createYear(2026)

        val error = assertFailsWith<DuplicateYearException> { service.createYear(2026) }
        assertEquals(2026, error.value)
    }

    @Test
    fun deleteYearRemovesItWithItsBarrels() = runTest {
        val year = service.createYear(2026)
        val barrel = fixture.barrels.createBarrel(year.id, BarrelInput(name = "Plum 1", addedAt = fixture.clock.now))

        service.deleteYear(year.id)

        assertNull(service.getYear(year.id))
        assertNull(fixture.barrels.getBarrel(barrel.id))
    }

    @Test
    fun deletingAMissingYearIsReported() = runTest {
        val error = assertFailsWith<NotFoundException> { service.deleteYear("missing") }
        assertEquals(EntityKind.YEAR, error.kind)
    }
}
