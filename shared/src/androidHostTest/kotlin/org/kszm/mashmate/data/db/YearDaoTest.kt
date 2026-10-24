package org.kszm.mashmate.data.db

import androidx.room3.Room
import androidx.sqlite.SQLiteException
import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.kszm.mashmate.domain.Year
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Instant

class YearDaoTest {

    private lateinit var database: MashMateDatabase
    private lateinit var dao: YearDao

    @BeforeTest
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder<MashMateDatabase>().buildMashMateDatabase()
        dao = database.yearDao()
    }

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertedYearCanBeReadBack() = runTest {
        val year = year("y2026", 2026)
        dao.insert(year)

        assertEquals(year, dao.getById("y2026"))
        assertEquals(year, dao.getByValue(2026))
        assertNull(dao.getById("missing"))
        assertNull(dao.getByValue(2025))
    }

    @Test
    fun observeAllListsNewestYearFirstAndFollowsChanges() = runTest {
        dao.insert(year("y2024", 2024))
        dao.insert(year("y2026", 2026))

        dao.observeAll().test {
            assertEquals(listOf(2026, 2024), awaitItem().map { it.value })

            dao.insert(year("y2025", 2025))
            assertEquals(listOf(2026, 2025, 2024), awaitItem().map { it.value })

            dao.deleteById("y2026")
            assertEquals(listOf(2025, 2024), awaitItem().map { it.value })
        }
    }

    @Test
    fun yearValueMustBeUnique() = runTest {
        dao.insert(year("a", 2026))
        assertFailsWith<SQLiteException> { dao.insert(year("b", 2026)) }
    }

    @Test
    fun idMustBeUnique() = runTest {
        dao.insert(year("a", 2025))
        assertFailsWith<SQLiteException> { dao.insert(year("a", 2026)) }
    }

    @Test
    fun deleteReportsWhetherARowWasRemoved() = runTest {
        dao.insert(year("y2026", 2026))

        assertEquals(1, dao.deleteById("y2026"))
        assertEquals(0, dao.deleteById("y2026"))
        assertNull(dao.getById("y2026"))
    }

    @Test
    fun entityMapsToAndFromDomainYear() {
        val domain = Year(
            id = "y2026",
            value = 2026,
            createdAt = Instant.parse("2026-01-01T10:15:30.123Z"),
            updatedAt = Instant.parse("2026-01-02T08:00:00Z"),
        )
        assertEquals(domain, domain.toEntity().toDomain())
    }

    private fun year(id: String, value: Int) = YearEntity(
        id = id,
        value = value,
        createdAt = 1_767_225_600_000,
        updatedAt = 1_767_225_600_000,
    )
}
