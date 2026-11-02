package org.kszm.mashmate.ui.barrel

import org.kszm.mashmate.domain.Sample
import org.kszm.mashmate.service.SampleWithAbv
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class BarrelSummaryTest {

    private val day0 = Instant.parse("2026-09-28T08:10:00Z")

    private fun sample(day: Int, temperature: Double? = null, ph: Double? = null, brix: Double? = null, abv: Double? = null) =
        SampleWithAbv(Sample("s$day", "b", day0 + day.days, temperature, ph, brix, null, day0, day0), abv)

    @Test
    fun eachValueComesFromTheNewestSampleThatHasIt() {
        val summary = BarrelSummary.of(
            listOf(
                sample(0, temperature = 18.5, ph = 3.62, brix = 18.2, abv = 0.0),
                sample(5, temperature = 21.0, brix = 10.3, abv = 4.6),
                sample(9), // note only
            ),
        )

        assertEquals(3, summary.sampleCount)
        assertEquals(day0 + 9.days, summary.lastSampleAt)
        assertEquals(listOf(21.0, 3.62, 10.3, 4.6, 18.2), with(summary) { listOf(temperatureC, ph, brix, abv, originalBrix) })
    }

    @Test
    fun withoutSamplesEverythingIsEmpty() {
        val summary = BarrelSummary.Empty

        assertEquals(0, summary.sampleCount)
        assertNull(summary.lastSampleAt)
        assertNull(summary.abv)
    }
}
