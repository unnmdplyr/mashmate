package org.kszm.mashmate.data

import androidx.room3.Room
import androidx.sqlite.SQLiteException
import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.kszm.mashmate.data.db.MashMateDatabase
import org.kszm.mashmate.data.db.buildMashMateDatabase
import org.kszm.mashmate.domain.Barrel
import org.kszm.mashmate.domain.Sample
import org.kszm.mashmate.domain.Year
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** The repositories against a real database: domain objects in, the same domain objects out. */
class RepositoriesTest {

    private lateinit var database: MashMateDatabase
    private lateinit var years: YearRepository
    private lateinit var barrels: BarrelRepository
    private lateinit var samples: SampleRepository

    private val t0 = Instant.parse("2026-09-28T08:10:00Z")
    private val year2026 = Year("y2026", 2026, t0, t0)
    private val plum = Barrel("plum", "y2026", "Plum 1", "Bistrica plums", "Plum", 200, t0, t0, t0)
    private val first = Sample("s1", "plum", t0, 18.5, 3.62, 18.2, "Mash filled", t0, t0)

    @BeforeTest
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder<MashMateDatabase>().buildMashMateDatabase()
        years = RoomYearRepository(database.yearDao())
        barrels = RoomBarrelRepository(database.barrelDao())
        samples = RoomSampleRepository(database.sampleDao())
    }

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun yearRoundTrip() = runTest {
        years.insert(year2026)

        assertEquals(year2026, years.getById("y2026"))
        assertEquals(year2026, years.getByValue(2026))
        years.observeAll().test { assertEquals(listOf(year2026), awaitItem()) }
        assertTrue(years.delete("y2026"))
        assertFalse(years.delete("y2026"))
        assertNull(years.getById("y2026"))
    }

    @Test
    fun barrelRoundTrip() = runTest {
        years.insert(year2026)
        barrels.insert(plum)
        val renamed = plum.copy(name = "Plum A", note = null, updatedAt = t0 + 1.hours)

        barrels.observeByYear("y2026").test {
            assertEquals(listOf(plum), awaitItem())
            assertEquals(listOf(plum), barrels.getByYear("y2026"))
            assertTrue(barrels.update(renamed))
            assertEquals(listOf(renamed), awaitItem())
        }
        assertFalse(barrels.update(plum.copy(id = "missing")))
        assertTrue(barrels.delete("plum"))
        assertFalse(barrels.delete("plum"))
    }

    @Test
    fun sampleRoundTrip() = runTest {
        years.insert(year2026)
        barrels.insert(plum)
        samples.insert(first)
        val corrected = first.copy(ph = 3.58, note = null)

        samples.observeByBarrel("plum").test {
            assertEquals(listOf(first), awaitItem())
            assertTrue(samples.update(corrected))
            assertEquals(listOf(corrected), awaitItem())
        }
        assertEquals(corrected, samples.getById("s1"))
        assertFalse(samples.update(first.copy(id = "missing")))
        assertTrue(samples.delete("s1"))
        assertFalse(samples.delete("s1"))
    }

    @Test
    fun constraintViolationsSurfaceAsSQLiteException() = runTest {
        years.insert(year2026)
        barrels.insert(plum)

        assertFailsWith<SQLiteException> { years.insert(year2026.copy(id = "other")) }
        assertFailsWith<SQLiteException> { barrels.insert(plum.copy(id = "other")) }
        assertFailsWith<SQLiteException> { samples.insert(first.copy(barrelId = "missing")) }
    }

    @Test
    fun deletingAYearRemovesEverythingUnderIt() = runTest {
        years.insert(year2026)
        barrels.insert(plum)
        samples.insert(first)

        assertTrue(years.delete("y2026"))

        assertNull(barrels.getById("plum"))
        assertNull(samples.getById("s1"))
    }
}
