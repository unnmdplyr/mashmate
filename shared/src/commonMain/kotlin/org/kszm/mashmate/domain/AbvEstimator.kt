package org.kszm.mashmate.domain

/**
 * Estimates the alcohol content (% ABV) from refractometer Brix readings.
 *
 * A refractometer reading is distorted by alcohol once fermentation has started, so the final gravity is
 * calculated with Sean Terrill's cubic correction. The formula was fitted to finished beer: it is reliable
 * near the end of fermentation, but early readings give too low (even negative) values, which are reported as 0.
 * The result is only displayed, never stored.
 */
object AbvEstimator {

    /**
     * ABV in percent from the original Brix (before fermentation) and the current Brix reading.
     * A current reading that is not below the original means no sugar has fermented yet, so the result is 0:
     * the formula alone would give up to about 1.4 % there for low original readings (around 5–14 °Bx).
     */
    fun estimate(originalBrix: Double, currentBrix: Double): Double {
        if (currentBrix >= originalBrix) return 0.0
        val ri = originalBrix
        val rf = currentBrix
        val originalGravity = 1 + ri / (258.6 - ri / 258.2 * 227.1)
        val finalGravity = 1 - 0.0044993 * ri + 0.011774 * rf +
            0.00027581 * ri * ri - 0.0012717 * rf * rf -
            0.0000072800 * ri * ri * ri + 0.000063293 * rf * rf * rf
        return ((originalGravity - finalGravity) * 131.25).coerceAtLeast(0.0)
    }

    /** The Brix of the barrel's earliest sample that has a Brix reading, or null if none has. */
    fun originalBrix(barrelSamples: List<Sample>): Double? =
        barrelSamples.filter { it.brix != null }.minByOrNull { it.takenAt }?.brix

    /** ABV for [sample], using the barrel's original Brix; null when either Brix value is missing. */
    fun estimate(sample: Sample, barrelSamples: List<Sample>): Double? {
        val currentBrix = sample.brix ?: return null
        val originalBrix = originalBrix(barrelSamples) ?: return null
        return estimate(originalBrix, currentBrix)
    }
}
