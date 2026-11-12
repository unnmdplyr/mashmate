package org.kszm.mashmate.service

import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.kszm.mashmate.domain.Barrel
import org.kszm.mashmate.domain.BarrelClosedException
import org.kszm.mashmate.domain.EntityKind
import org.kszm.mashmate.domain.Field
import org.kszm.mashmate.domain.NotFoundException
import org.kszm.mashmate.domain.Sample
import org.kszm.mashmate.domain.ValidationError
import org.kszm.mashmate.domain.ValidationException
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class SampleServiceTest {

    private val fixture = ServiceFixture()
    private val service = fixture.samples
    private val day0 = Instant.parse("2026-09-28T08:10:00Z")

    @AfterTest
    fun tearDown() = fixture.close()

    private suspend fun plumBarrel(): Barrel {
        val year = fixture.years.createYear(2026)
        return fixture.barrels.createBarrel(year.id, BarrelInput(name = "Plum 1", addedAt = day0))
    }

    @Test
    fun createSampleTrimsTheNote() = runTest {
        val barrel = plumBarrel()

        val sample = service.createSample(barrel.id, SampleInput(takenAt = day0, temperatureC = 18.5, note = "  Stirred "))

        val now = fixture.clock.now
        assertEquals(Sample("id3", barrel.id, day0, 18.5, null, null, "Stirred", now, now), sample)
        assertEquals(sample, service.getSample(sample.id))
    }

    @Test
    fun sampleNeedsAnExistingBarrel() = runTest {
        val error = assertFailsWith<NotFoundException> { service.createSample("missing", SampleInput(takenAt = day0, ph = 3.5)) }
        assertEquals(EntityKind.BARREL, error.kind)
    }

    @Test
    fun aSampleWithNothingFilledInIsRejected() = runTest {
        val barrel = plumBarrel()

        val error = assertFailsWith<ValidationException> {
            service.createSample(barrel.id, SampleInput(takenAt = day0, note = "   "))
        }
        assertEquals(listOf(ValidationError.NothingMeasured), error.errors)
    }

    @Test
    fun samplesComeOldestFirstWithAbvFromTheFirstBrixReading() = runTest {
        val barrel = plumBarrel()
        service.createSample(barrel.id, SampleInput(takenAt = day0 + 20.days, brix = 4.9))
        service.createSample(barrel.id, SampleInput(takenAt = day0 + 11.days, note = "Added 5 L water"))
        service.createSample(barrel.id, SampleInput(takenAt = day0, brix = 18.2))

        service.observeSamples(barrel.id).test {
            val list = awaitItem()
            assertEquals(listOf(18.2, null, 4.9), list.map { it.sample.brix })
            assertEquals(0.0, list[0].estimatedAbv)
            assertNull(list[1].estimatedAbv)
            assertEquals(9.82, list[2].estimatedAbv!!, 0.01)
        }
    }

    @Test
    fun updateChangesValuesAndKeepsCreatedAt() = runTest {
        val barrel = plumBarrel()
        val created = service.createSample(barrel.id, SampleInput(takenAt = day0, ph = 3.62, note = "First"))
        fixture.clock.now += 1.hours

        val updated = service.updateSample(created.id, SampleInput(takenAt = day0 + 1.hours, ph = 3.58))

        val expected = created.copy(takenAt = day0 + 1.hours, ph = 3.58, note = null, updatedAt = fixture.clock.now)
        assertEquals(expected, updated)
        assertEquals(expected, service.getSample(created.id))
    }

    @Test
    fun updateValidatesTheValues() = runTest {
        val barrel = plumBarrel()
        val created = service.createSample(barrel.id, SampleInput(takenAt = day0, ph = 3.62))

        val error = assertFailsWith<ValidationException> {
            service.updateSample(created.id, SampleInput(takenAt = day0, ph = 15.0))
        }
        assertEquals(listOf(ValidationError.OutOfRange(Field.PH, 0.0, 14.0)), error.errors)
        assertEquals(created, service.getSample(created.id))
    }

    @Test
    fun deleteSampleRemovesIt() = runTest {
        val barrel = plumBarrel()
        val sample = service.createSample(barrel.id, SampleInput(takenAt = day0, brix = 18.2))

        service.deleteSample(sample.id)

        assertNull(service.getSample(sample.id))
    }

    @Test
    fun missingSamplesAreReported() = runTest {
        val input = SampleInput(takenAt = day0, ph = 3.5)
        assertEquals(EntityKind.SAMPLE, assertFailsWith<NotFoundException> { service.updateSample("missing", input) }.kind)
        assertEquals(EntityKind.SAMPLE, assertFailsWith<NotFoundException> { service.deleteSample("missing") }.kind)
    }

    @Test
    fun samplesOfAClosedBarrelCannotBeAddedChangedOrDeletedUntilItIsReopened() = runTest {
        val barrel = plumBarrel()
        val sample = service.createSample(barrel.id, SampleInput(takenAt = day0, brix = 18.2))
        fixture.barrels.closeBarrel(barrel.id, day0 + 20.days, "Distilled")

        assertFailsWith<BarrelClosedException> { service.createSample(barrel.id, SampleInput(takenAt = day0, brix = 5.0)) }
        assertFailsWith<BarrelClosedException> { service.updateSample(sample.id, SampleInput(takenAt = day0, brix = 5.0)) }
        assertFailsWith<BarrelClosedException> { service.deleteSample(sample.id) }
        assertEquals(sample, service.getSample(sample.id))

        fixture.barrels.reopenBarrel(barrel.id)
        assertEquals(5.0, service.updateSample(sample.id, SampleInput(takenAt = day0, brix = 5.0)).brix)
        service.deleteSample(sample.id)
        assertNull(service.getSample(sample.id))
    }
}
