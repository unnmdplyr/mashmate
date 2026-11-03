package org.kszm.mashmate.ui.barrel

import org.kszm.mashmate.domain.Sample
import org.kszm.mashmate.service.SampleWithAbv
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class ChartModelTest {

    private val day0 = Instant.parse("2026-09-28T08:00:00Z")

    private fun sample(day: Int, brix: Double? = null, ph: Double? = null, abv: Double? = null) =
        SampleWithAbv(Sample("s$day", "b", day0 + day.days, null, ph, brix, null, day0, day0), abv)

    @Test
    fun pointsArePlacedByTimeAcrossAllSamples() {
        val samples = listOf(sample(0, brix = 18.2), sample(10, ph = 3.4), sample(20, brix = 4.9))

        val model = ChartModel.of(samples, ChartMetric.BRIX)

        assertEquals(listOf(0f to 18.2, 1f to 4.9), model.points.map { it.x to it.value })
        assertEquals(listOf(day0, day0 + 5.days, day0 + 10.days, day0 + 15.days, day0 + 20.days), model.xLabels)
    }

    @Test
    fun theBaseRangeIsUsedWhenTheReadingsFitIn() {
        val model = ChartModel.of(listOf(sample(0, brix = 18.2), sample(5, brix = 9.0)), ChartMetric.BRIX)

        assertEquals(0.0 to 20.0, model.yMin to model.yMax)
        assertEquals(listOf(0.0, 5.0, 10.0, 15.0, 20.0), model.yTicks)
        assertEquals(0.5f, model.yFraction(10.0))
    }

    @Test
    fun aReadingOutsideTheBaseRangeWidensItToWholeSteps() {
        val model = ChartModel.of(listOf(sample(0, brix = 23.4), sample(5, brix = 12.0)), ChartMetric.BRIX)

        assertEquals(0.0 to 25.0, model.yMin to model.yMax)
        assertEquals(listOf(0.0, 5.0, 10.0, 15.0, 20.0, 25.0), model.yTicks)
    }

    @Test
    fun aWideRangeGetsFewerWiderTicks() {
        val model = ChartModel.of(listOf(sample(0, ph = 2.1), sample(5, ph = 4.6)), ChartMetric.PH)

        // 2.0–4.75 in 0.25 steps would be 11 intervals; doubling the step twice gives whole units.
        assertEquals(2.0 to 5.0, model.yMin to model.yMax)
        assertEquals(listOf(2.0, 3.0, 4.0, 5.0), model.yTicks)
    }

    @Test
    fun theAbvChartUsesTheEstimates() {
        val model = ChartModel.of(listOf(sample(0, brix = 18.2, abv = 0.0), sample(9, brix = 6.1, abv = 8.4)), ChartMetric.ABV)

        assertEquals(listOf(0.0, 8.4), model.points.map { it.value })
    }

    @Test
    fun aSingleSampleSitsInTheMiddle() {
        val model = ChartModel.of(listOf(sample(0, brix = 18.2)), ChartMetric.BRIX)

        assertEquals(0.5f, model.points.single().x)
        assertEquals(listOf(day0), model.xLabels)
    }

    @Test
    fun noReadingsForTheMetricMeansNoPoints() {
        val model = ChartModel.of(listOf(sample(0, brix = 18.2)), ChartMetric.PH)

        assertEquals(emptyList(), model.points)
        assertEquals(3.0 to 4.0, model.yMin to model.yMax)
    }
}
