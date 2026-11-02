package org.kszm.mashmate.ui.barrel

import org.kszm.mashmate.domain.AbvEstimator
import org.kszm.mashmate.service.SampleWithAbv
import kotlin.time.Instant

/**
 * What a barrel's tiles show: the newest known value of each measurement, and the ABV estimated from the newest
 * Brix. Each value comes from the newest sample that has it, so a note-only sample does not empty the tiles.
 */
data class BarrelSummary(
    val sampleCount: Int,
    val lastSampleAt: Instant?,
    val temperatureC: Double?,
    val ph: Double?,
    val brix: Double?,
    val abv: Double?,
    /** The Brix the ABV estimate starts from: the barrel's earliest Brix reading. */
    val originalBrix: Double?,
) {
    companion object {
        /** [samples] oldest first, as the sample service lists them. */
        fun of(samples: List<SampleWithAbv>): BarrelSummary {
            val newestBrix = samples.lastOrNull { it.sample.brix != null }
            return BarrelSummary(
                sampleCount = samples.size,
                lastSampleAt = samples.maxOfOrNull { it.sample.takenAt },
                temperatureC = samples.lastOrNull { it.sample.temperatureC != null }?.sample?.temperatureC,
                ph = samples.lastOrNull { it.sample.ph != null }?.sample?.ph,
                brix = newestBrix?.sample?.brix,
                abv = newestBrix?.estimatedAbv,
                originalBrix = AbvEstimator.originalBrix(samples.map { it.sample }),
            )
        }

        val Empty = of(emptyList())
    }
}
