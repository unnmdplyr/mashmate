package org.kszm.mashmate.service

import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.kszm.mashmate.domain.Barrel
import org.kszm.mashmate.domain.BarrelClosedException
import org.kszm.mashmate.domain.DuplicateBarrelNameException
import org.kszm.mashmate.domain.EntityKind
import org.kszm.mashmate.domain.Field
import org.kszm.mashmate.domain.NotFoundException
import org.kszm.mashmate.domain.ValidationError
import org.kszm.mashmate.domain.ValidationException
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class BarrelServiceTest {

    private val fixture = ServiceFixture()
    private val service = fixture.barrels
    private val addedAt = Instant.parse("2026-09-28T06:00:00Z")

    @AfterTest
    fun tearDown() = fixture.close()

    @Test
    fun createBarrelTrimsTextAndStoresEmptyOptionalTextAsNull() = runTest {
        val year = fixture.years.createYear(2026)

        val barrel = service.createBarrel(
            year.id,
            BarrelInput(name = "  Plum 1 ", note = "   ", fruitType = " Plum ", volumeLiters = 200, addedAt = addedAt),
        )

        val now = fixture.clock.now
        assertEquals(Barrel("id2", year.id, "Plum 1", null, "Plum", 200, addedAt, now, now), barrel)
        assertEquals(barrel, service.getBarrel(barrel.id))
    }

    @Test
    fun barrelNeedsAnExistingYear() = runTest {
        val error = assertFailsWith<NotFoundException> { service.createBarrel("missing", input("Plum 1")) }
        assertEquals(EntityKind.YEAR, error.kind)
    }

    @Test
    fun invalidFieldsAreRejected() = runTest {
        val year = fixture.years.createYear(2026)

        val error = assertFailsWith<ValidationException> {
            service.createBarrel(year.id, input("   ").copy(volumeLiters = 1001))
        }
        assertEquals(
            listOf(ValidationError.Required(Field.NAME), ValidationError.OutOfRange(Field.VOLUME_LITERS, 1.0, 1000.0)),
            error.errors,
        )
    }

    @Test
    fun nameIsUniqueWithinTheYearIgnoringCaseAndAccents() = runTest {
        val y2026 = fixture.years.createYear(2026)
        val y2025 = fixture.years.createYear(2025)
        service.createBarrel(y2026.id, input("Körte"))

        assertFailsWith<DuplicateBarrelNameException> { service.createBarrel(y2026.id, input("KÖRTE")) }
        assertFailsWith<DuplicateBarrelNameException> { service.createBarrel(y2026.id, input(" körte ")) }
        service.createBarrel(y2025.id, input("Körte"))
    }

    @Test
    fun updateChangesFieldsAndKeepsCreatedAt() = runTest {
        val year = fixture.years.createYear(2026)
        val created = service.createBarrel(year.id, input("Plum 1").copy(note = "Bistrica", volumeLiters = 200))
        fixture.clock.now += 1.hours

        val updated = service.updateBarrel(created.id, input("Plum A").copy(fruitType = "Plum"))

        val expected = created.copy(name = "Plum A", note = null, fruitType = "Plum", volumeLiters = null, updatedAt = fixture.clock.now)
        assertEquals(expected, updated)
        assertEquals(expected, service.getBarrel(created.id))
    }

    @Test
    fun updateMayChangeOnlyTheCaseOfItsOwnName() = runTest {
        val year = fixture.years.createYear(2026)
        val plum = service.createBarrel(year.id, input("Plum 1"))
        service.createBarrel(year.id, input("Apricot"))

        assertEquals("PLUM 1", service.updateBarrel(plum.id, input("PLUM 1")).name)
        assertFailsWith<DuplicateBarrelNameException> { service.updateBarrel(plum.id, input("apricot")) }
    }

    @Test
    fun barrelsOfAYearAreListedInTheOrderAdded() = runTest {
        val year = fixture.years.createYear(2026)
        service.createBarrel(year.id, input("Pear").copy(addedAt = addedAt + 2.hours))
        service.createBarrel(year.id, input("Plum").copy(addedAt = addedAt))

        service.observeBarrels(year.id).test {
            assertEquals(listOf("Plum", "Pear"), awaitItem().map { it.name })
        }
    }

    @Test
    fun anObservedBarrelShowsItsChangesAndItsDeletion() = runTest {
        val year = fixture.years.createYear(2026)
        val barrel = service.createBarrel(year.id, input("Plum 1"))

        service.observeBarrel(barrel.id).test {
            assertEquals("Plum 1", awaitItem()?.name)
            service.updateBarrel(barrel.id, input("Plum 2"))
            assertEquals("Plum 2", awaitItem()?.name)
            service.deleteBarrel(barrel.id)
            assertNull(awaitItem())
        }
    }

    @Test
    fun deleteBarrelRemovesItWithItsSamples() = runTest {
        val year = fixture.years.createYear(2026)
        val barrel = service.createBarrel(year.id, input("Plum 1"))
        val sample = fixture.samples.createSample(barrel.id, SampleInput(takenAt = addedAt, brix = 18.2))

        service.deleteBarrel(barrel.id)

        assertNull(service.getBarrel(barrel.id))
        assertNull(fixture.samples.getSample(sample.id))
    }

    @Test
    fun missingBarrelsAreReported() = runTest {
        assertEquals(EntityKind.BARREL, assertFailsWith<NotFoundException> { service.updateBarrel("missing", input("X")) }.kind)
        assertEquals(EntityKind.BARREL, assertFailsWith<NotFoundException> { service.deleteBarrel("missing") }.kind)
        assertEquals(EntityKind.BARREL, assertFailsWith<NotFoundException> { service.closeBarrel("missing", addedAt, null) }.kind)
        assertEquals(EntityKind.BARREL, assertFailsWith<NotFoundException> { service.reopenBarrel("missing") }.kind)
    }

    @Test
    fun closingStoresTheDateAndTheTrimmedNote() = runTest {
        val barrel = service.createBarrel(fixture.years.createYear(2026).id, input("Plum 1"))
        val closedAt = Instant.parse("2026-10-25T10:00:00Z")
        fixture.clock.now += 1.hours

        val closed = service.closeBarrel(barrel.id, closedAt, "  Distilled ")

        assertEquals(barrel.copy(closed = true, closedAt = closedAt, closedNote = "Distilled", updatedAt = fixture.clock.now), closed)
        assertEquals(closed, service.getBarrel(barrel.id))
        assertNull(service.closeBarrel(barrel.id, closedAt, "   ").closedNote)
    }

    @Test
    fun aClosedBarrelCannotBeEditedButCanBeDeleted() = runTest {
        val barrel = service.createBarrel(fixture.years.createYear(2026).id, input("Plum 1"))
        service.closeBarrel(barrel.id, addedAt, null)

        assertEquals(barrel.id, assertFailsWith<BarrelClosedException> { service.updateBarrel(barrel.id, input("Plum 2")) }.barrelId)
        assertEquals("Plum 1", service.getBarrel(barrel.id)?.name)

        service.deleteBarrel(barrel.id)
        assertNull(service.getBarrel(barrel.id))
    }

    @Test
    fun reopeningKeepsTheClosingDateAndNoteForTheNextClose() = runTest {
        val barrel = service.createBarrel(fixture.years.createYear(2026).id, input("Plum 1"))
        val firstClose = Instant.parse("2026-10-25T10:00:00Z")
        service.closeBarrel(barrel.id, firstClose, "Distilled")

        val reopened = service.reopenBarrel(barrel.id)

        assertEquals(listOf(false, firstClose, "Distilled"), with(reopened) { listOf(closed, closedAt, closedNote) })
        assertEquals("Plum 2", service.updateBarrel(barrel.id, input("Plum 2")).name)
        // Closing again may change the date and note.
        val secondClose = Instant.parse("2026-11-02T10:00:00Z")
        val closedAgain = service.closeBarrel(barrel.id, secondClose, "Thrown away")
        assertEquals(listOf(true, secondClose, "Thrown away"), with(closedAgain) { listOf(closed, closedAt, closedNote) })
    }

    @Test
    fun reopeningAnOpenBarrelChangesNothing() = runTest {
        val barrel = service.createBarrel(fixture.years.createYear(2026).id, input("Plum 1"))
        fixture.clock.now += 1.hours

        assertEquals(barrel, service.reopenBarrel(barrel.id))
    }

    @Test
    fun aTooLongClosingNoteIsRejected() = runTest {
        val barrel = service.createBarrel(fixture.years.createYear(2026).id, input("Plum 1"))

        val error = assertFailsWith<ValidationException> { service.closeBarrel(barrel.id, addedAt, "x".repeat(65)) }

        assertEquals(listOf(ValidationError.TooLong(Field.CLOSED_NOTE, 64)), error.errors)
        assertEquals(false, service.getBarrel(barrel.id)?.closed)
    }

    private fun input(name: String) = BarrelInput(name = name, addedAt = addedAt)
}
