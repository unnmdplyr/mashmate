package org.kszm.mashmate.data.db

import androidx.room3.Room
import androidx.sqlite.SQLiteException
import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.kszm.mashmate.domain.Sample
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Instant

class SampleDaoTest {

    private lateinit var database: MashMateDatabase
    private lateinit var dao: SampleDao

    @BeforeTest
    fun setUp() = runTest {
        database = Room.inMemoryDatabaseBuilder<MashMateDatabase>().buildMashMateDatabase()
        dao = database.sampleDao()
        database.yearDao().insert(YearEntity("y2026", 2026, 0, 0))
        database.barrelDao().insert(barrel("plum", "Plum 1"))
        database.barrelDao().insert(barrel("pear", "Pear Williams"))
    }

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertedSampleCanBeReadBack() = runTest {
        val full = sample("s1", takenAt = 1, brix = 18.2, note = "Mash filled, yeast pitched")
        val noteOnly = sample("s2", takenAt = 2, temperatureC = null, ph = null, brix = null, note = "Stirred")
        dao.insert(full)
        dao.insert(noteOnly)

        assertEquals(full, dao.getById("s1"))
        assertEquals(noteOnly, dao.getById("s2"))
        assertNull(dao.getById("missing"))
    }

    @Test
    fun observeByBarrelListsOnlyThatBarrelOldestFirst() = runTest {
        dao.insert(sample("late", takenAt = 300))
        dao.insert(sample("early", takenAt = 100))
        dao.insert(sample("other", takenAt = 50, barrelId = "pear"))

        dao.observeByBarrel("plum").test {
            assertEquals(listOf("early", "late"), awaitItem().map { it.id })

            dao.insert(sample("middle", takenAt = 200))
            assertEquals(listOf("early", "middle", "late"), awaitItem().map { it.id })
        }
    }

    @Test
    fun sampleNeedsAnExistingBarrel() = runTest {
        assertFailsWith<SQLiteException> { dao.insert(sample("s1", barrelId = "missing")) }
    }

    @Test
    fun idMustBeUnique() = runTest {
        dao.insert(sample("s1"))
        assertFailsWith<SQLiteException> { dao.insert(sample("s1", takenAt = 5)) }
    }

    @Test
    fun updateChangesAllFields() = runTest {
        dao.insert(sample("s1"))
        val changed = sample("s1", takenAt = 9, temperatureC = null, ph = 3.36, brix = null, note = null)

        assertEquals(1, dao.update(changed))
        assertEquals(changed, dao.getById("s1"))
        assertEquals(0, dao.update(sample("missing")))
    }

    @Test
    fun deletingTheBarrelDeletesItsSamples() = runTest {
        dao.insert(sample("s1"))
        dao.insert(sample("s2", barrelId = "pear"))

        database.barrelDao().deleteById("plum")

        assertNull(dao.getById("s1"))
        assertEquals(sample("s2", barrelId = "pear"), dao.getById("s2"))
    }

    @Test
    fun deletingTheYearDeletesBarrelsAndSamples() = runTest {
        dao.insert(sample("s1"))
        dao.insert(sample("s2", barrelId = "pear"))

        database.yearDao().deleteById("y2026")

        assertNull(dao.getById("s1"))
        assertNull(dao.getById("s2"))
    }

    @Test
    fun deleteReportsWhetherARowWasRemoved() = runTest {
        dao.insert(sample("s1"))

        assertEquals(1, dao.deleteById("s1"))
        assertEquals(0, dao.deleteById("s1"))
    }

    @Test
    fun entityMapsToAndFromDomainSample() {
        val time = Instant.parse("2026-10-18T08:40:00.500Z")
        val full = Sample("s1", "plum", time, 17.2, 3.36, 4.9, "Nearly done", time, time)
        val noteOnly = full.copy(temperatureC = null, ph = null, brix = null)

        assertEquals(full, full.toEntity().toDomain())
        assertEquals(noteOnly, noteOnly.toEntity().toDomain())
    }

    private fun barrel(id: String, name: String) =
        BarrelEntity(id, "y2026", name, null, null, null, addedAt = 0, createdAt = 0, updatedAt = 0)

    private fun sample(
        id: String,
        barrelId: String = "plum",
        takenAt: Long = 0,
        temperatureC: Double? = 18.5,
        ph: Double? = 3.62,
        brix: Double? = 18.2,
        note: String? = null,
    ) = SampleEntity(id, barrelId, takenAt, temperatureC, ph, brix, note, createdAt = 0, updatedAt = 0)
}
