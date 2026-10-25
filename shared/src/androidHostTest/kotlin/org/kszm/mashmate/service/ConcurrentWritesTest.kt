package org.kszm.mashmate.service

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.kszm.mashmate.domain.DuplicateBarrelNameException
import org.kszm.mashmate.domain.DuplicateYearException
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant

/**
 * Two saves started at the same time (a double tap, or an import next to the UI) must behave as if one ran
 * after the other: the second one sees the first one's data and gets the proper error.
 */
class ConcurrentWritesTest {

    private val fixture = ServiceFixture()

    @AfterTest
    fun tearDown() = fixture.close()

    @Test
    fun concurrentCreatesOfTheSameYearLetOnlyOneThrough() = runTest {
        val results = List(2) { async { runCatching { fixture.years.createYear(2026) } } }.awaitAll()

        assertEquals(1, results.count { it.isSuccess })
        assertIs<DuplicateYearException>(results.single { it.isFailure }.exceptionOrNull())
    }

    @Test
    fun concurrentCreatesOfTheSameBarrelNameLetOnlyOneThrough() = runTest {
        val year = fixture.years.createYear(2026)
        val addedAt = Instant.parse("2026-10-20T08:00:00Z")

        // The database alone would accept both: its case-insensitive index only covers A-Z.
        val results = listOf("Körte", "KÖRTE").map { name ->
            async { runCatching { fixture.barrels.createBarrel(year.id, BarrelInput(name = name, addedAt = addedAt)) } }
        }.awaitAll()

        assertEquals(1, results.count { it.isSuccess })
        assertIs<DuplicateBarrelNameException>(results.single { it.isFailure }.exceptionOrNull())
        assertEquals(1, fixture.barrels.observeBarrels(year.id).first().size)
    }
}
