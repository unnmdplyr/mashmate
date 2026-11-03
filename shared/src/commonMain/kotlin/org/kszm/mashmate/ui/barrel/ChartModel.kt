package org.kszm.mashmate.ui.barrel

import org.kszm.mashmate.service.SampleWithAbv
import org.kszm.mashmate.ui.theme.Metric
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.time.Instant

/**
 * The values the barrel chart can show. [baseRange] is the y axis for typical readings, widened when a reading
 * falls outside it; [step] is the distance between its tick values. [valueDecimals] is how a single reading is written.
 */
enum class ChartMetric(
    val label: String,
    val title: String,
    val unit: String,
    val metric: Metric,
    val baseRange: ClosedFloatingPointRange<Double>,
    val step: Double,
    val tickDecimals: Int,
    val valueDecimals: Int,
) {
    BRIX("Brix", "Sugar over time", "°Bx", Metric.BRIX, 0.0..20.0, 5.0, 0, 1),
    PH("pH", "pH over time", "pH", Metric.PH, 3.0..4.0, 0.25, 2, 2),
    TEMPERATURE("Temp", "Temperature over time", "°C", Metric.TEMPERATURE, 10.0..30.0, 5.0, 0, 1),
    ABV("ABV", "Estimated ABV", "% vol", Metric.ABV, 0.0..12.0, 3.0, 0, 1),
    ;

    fun valueOf(sample: SampleWithAbv): Double? = when (this) {
        BRIX -> sample.sample.brix
        PH -> sample.sample.ph
        TEMPERATURE -> sample.sample.temperatureC
        ABV -> sample.estimatedAbv
    }
}

/** A reading on the chart: [x] is its time as a fraction of the chart's width (0 = first sample, 1 = last). */
data class ChartPoint(val x: Float, val value: Double, val takenAt: Instant)

/**
 * What the barrel chart draws for one [metric]: its points in time order, the y axis with its tick values,
 * and the dates along the x axis. The x axis spans all the barrel's samples, so it stays put when the metric changes.
 */
data class ChartModel(
    val metric: ChartMetric,
    val points: List<ChartPoint>,
    val yMin: Double,
    val yMax: Double,
    /** From [yMin] to [yMax]. */
    val yTicks: List<Double>,
    /** Evenly spaced from the first to the last sample; a single date when they are on the same moment. */
    val xLabels: List<Instant>,
) {
    /** Where [value] sits on the y axis: 0 at the bottom, 1 at the top. */
    fun yFraction(value: Double): Float = ((value - yMin) / (yMax - yMin)).toFloat()

    companion object {
        private const val MAX_TICK_INTERVALS = 5
        private const val X_LABELS = 5

        /** [samples] oldest first, as the sample service lists them. */
        fun of(samples: List<SampleWithAbv>, metric: ChartMetric): ChartModel {
            val start = samples.minOfOrNull { it.sample.takenAt }
            val end = samples.maxOfOrNull { it.sample.takenAt }
            val span = if (start != null && end != null) (end - start).inWholeMilliseconds else 0L

            val points = samples.mapNotNull { sample ->
                val value = metric.valueOf(sample) ?: return@mapNotNull null
                val elapsed = (sample.sample.takenAt - start!!).inWholeMilliseconds
                ChartPoint(if (span == 0L) 0.5f else elapsed.toFloat() / span, value, sample.sample.takenAt)
            }.sortedBy { it.takenAt }

            // Widen the base range to the readings, snapped to whole steps.
            val values = points.map { it.value }
            val low = floor(minOf(metric.baseRange.start, values.minOrNull() ?: metric.baseRange.start) / metric.step) * metric.step
            val high = ceil(maxOf(metric.baseRange.endInclusive, values.maxOrNull() ?: metric.baseRange.endInclusive) / metric.step) * metric.step

            // Fewer, wider ticks when a widened range would need too many.
            var tickStep = metric.step
            while ((high - low) / tickStep > MAX_TICK_INTERVALS) tickStep *= 2
            val top = low + ceil((high - low) / tickStep) * tickStep
            val ticks = generateSequence(low) { it + tickStep }.takeWhile { it <= top + tickStep / 2 }.toList()

            val xLabels = when {
                start == null || end == null -> emptyList()
                span == 0L -> listOf(start)
                else -> (0 until X_LABELS).map { i -> start + (end - start) * (i.toDouble() / (X_LABELS - 1)) }
            }
            return ChartModel(metric, points, low, top, ticks, xLabels)
        }
    }
}
