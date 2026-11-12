package org.kszm.mashmate.data.db

import androidx.room3.Room
import androidx.sqlite.SQLiteException
import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.kszm.mashmate.domain.Barrel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Instant

class BarrelDaoTest {

    private lateinit var database: MashMateDatabase
    private lateinit var dao: BarrelDao

    @BeforeTest
    fun setUp() = runTest {
        database = Room.inMemoryDatabaseBuilder<MashMateDatabase>().buildMashMateDatabase()
        dao = database.barrelDao()
        database.yearDao().insert(YearEntity("y2025", 2025, 0, 0))
        database.yearDao().insert(YearEntity("y2026", 2026, 0, 0))
    }

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertedBarrelCanBeReadBack() = runTest {
        val barrel = barrel("plum", "Plum 1")
        dao.insert(barrel)

        assertEquals(barrel, dao.getById("plum"))
        assertNull(dao.getById("missing"))
    }

    @Test
    fun observeByYearListsOnlyThatYearInOrderAdded() = runTest {
        dao.insert(barrel("pear", "Pear Williams", addedAt = 3))
        dao.insert(barrel("plum", "Plum 1", addedAt = 1))
        dao.insert(barrel("old", "Quince", yearId = "y2025"))

        dao.observeByYear("y2026").test {
            assertEquals(listOf("Plum 1", "Pear Williams"), awaitItem().map { it.name })

            dao.insert(barrel("apricot", "Apricot", addedAt = 2))
            assertEquals(listOf("Plum 1", "Apricot", "Pear Williams"), awaitItem().map { it.name })
        }
    }

    @Test
    fun nameIsUniqueWithinAYearIgnoringCase() = runTest {
        dao.insert(barrel("a", "Plum 1"))

        assertFailsWith<SQLiteException> { dao.insert(barrel("b", "Plum 1")) }
        assertFailsWith<SQLiteException> { dao.insert(barrel("c", "PLUM 1")) }
        dao.insert(barrel("d", "Plum 1", yearId = "y2025"))
    }

    @Test
    fun barrelNeedsAnExistingYear() = runTest {
        assertFailsWith<SQLiteException> { dao.insert(barrel("a", "Plum 1", yearId = "y1999")) }
    }

    @Test
    fun updateChangesAllFields() = runTest {
        dao.insert(barrel("plum", "Plum 1"))
        val changed = barrel("plum", "Plum 2").copy(note = null, fruitType = null, volumeLiters = null, updatedAt = 99)

        assertEquals(1, dao.update(changed))
        assertEquals(changed, dao.getById("plum"))
        assertEquals(0, dao.update(barrel("missing", "Nothing")))
    }

    @Test
    fun updateCannotTakeANameUsedInTheYear() = runTest {
        dao.insert(barrel("a", "Plum 1"))
        dao.insert(barrel("b", "Apricot"))

        assertFailsWith<SQLiteException> { dao.update(barrel("b", "plum 1")) }
    }

    @Test
    fun deletingTheYearDeletesItsBarrels() = runTest {
        dao.insert(barrel("plum", "Plum 1"))
        dao.insert(barrel("old", "Quince", yearId = "y2025"))

        database.yearDao().deleteById("y2026")

        assertNull(dao.getById("plum"))
        assertEquals(barrel("old", "Quince", yearId = "y2025"), dao.getById("old"))
    }

    @Test
    fun deleteReportsWhetherARowWasRemoved() = runTest {
        dao.insert(barrel("plum", "Plum 1"))

        assertEquals(1, dao.deleteById("plum"))
        assertEquals(0, dao.deleteById("plum"))
    }

    @Test
    fun entityMapsToAndFromDomainBarrel() {
        val time = Instant.parse("2026-09-28T08:00:00.250Z")
        val full = Barrel("plum", "y2026", "Plum 1", "Bistrica plums", "Plum", 200, time, time, time)
        val minimal = full.copy(note = null, fruitType = null, volumeLiters = null)
        val closed = full.copy(closed = true, closedAt = time, closedNote = "Distilled")

        assertEquals(full, full.toEntity().toDomain())
        assertEquals(minimal, minimal.toEntity().toDomain())
        assertEquals(closed, closed.toEntity().toDomain())
    }

    private fun barrel(id: String, name: String, yearId: String = "y2026", addedAt: Long = 0) = BarrelEntity(
        id = id,
        yearId = yearId,
        name = name,
        note = "Bistrica plums",
        fruitType = "Plum",
        volumeLiters = 200,
        addedAt = addedAt,
        createdAt = 0,
        updatedAt = 0,
    )
}
