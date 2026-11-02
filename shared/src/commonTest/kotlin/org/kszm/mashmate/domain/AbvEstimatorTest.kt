package org.kszm.mashmate.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class AbvEstimatorTest {

    @Test
    fun estimatesFinishedFermentation() {
        // Reference values calculated independently with the same formula.
        assertEquals(9.82, AbvEstimator.estimate(18.2, 4.9), 0.01)
        assertEquals(6.52, AbvEstimator.estimate(12.0, 3.0), 0.01)
    }

    @Test
    fun lowerBrixMeansMoreAlcohol() {
        val readings = listOf(12.0, 10.3, 8.6, 7.2, 6.1, 4.9)
        val estimates = readings.map { AbvEstimator.estimate(18.2, it) }
        assertEquals(estimates.sorted(), estimates)
    }

    @Test
    fun earlyReadingsAreNeverNegative() {
        assertEquals(0.0, AbvEstimator.estimate(18.2, 18.2))
        assertEquals(0.0, AbvEstimator.estimate(18.2, 17.6))
        assertEquals(0.0, AbvEstimator.estimate(0.0, 0.0))
    }

    @Test
    fun noAlcoholWhileTheBrixHasNotDropped() {
        // The formula alone gives about 1.4 % and 0.2 % for these; nothing has fermented, so it must be 0.
        assertEquals(0.0, AbvEstimator.estimate(10.3, 10.3))
        assertEquals(0.0, AbvEstimator.estimate(5.0, 5.0))
        assertEquals(0.0, AbvEstimator.estimate(10.3, 11.0))
    }

    @Test
    fun originalBrixIsTheEarliestSampleWithBrix() {
        val samples = listOf(
            sample("2026-09-30T08:00:00Z", brix = 14.1),
            sample("2026-09-28T08:00:00Z", brix = null),
            sample("2026-09-28T19:00:00Z", brix = 17.6),
            sample("2026-09-29T08:00:00Z", brix = 15.9),
        )
        assertEquals(17.6, AbvEstimator.originalBrix(samples))
        assertNull(AbvEstimator.originalBrix(listOf(sample("2026-09-28T08:00:00Z", brix = null))))
    }

    @Test
    fun estimateForSampleUsesTheBarrelsOriginalBrix() {
        val first = sample("2026-09-28T08:00:00Z", brix = 18.2)
        val last = sample("2026-10-18T08:00:00Z", brix = 4.9)
        val noteOnly = sample("2026-10-09T12:00:00Z", brix = null)
        val barrel = listOf(last, noteOnly, first)

        assertEquals(9.82, AbvEstimator.estimate(last, barrel)!!, 0.01)
        assertEquals(0.0, AbvEstimator.estimate(first, barrel))
        assertNull(AbvEstimator.estimate(noteOnly, barrel))
    }

    private fun sample(takenAt: String, brix: Double?): Sample {
        val time = Instant.parse(takenAt)
        return Sample(
            id = takenAt, barrelId = "b1", takenAt = time,
            temperatureC = null, ph = null, brix = brix, note = "x",
            createdAt = time, updatedAt = time,
        )
    }
}
