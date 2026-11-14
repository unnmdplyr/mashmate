package org.kszm.mashmate.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import org.kszm.mashmate.ui.icons.LucideIcons

/**
 * The values shown per sample, each with its own colours: [tint] fills its tiles, [accent] colours its icon,
 * and [chart] draws its line. The muted colours are the same ones greyed and darker, for a closed barrel.
 * ABV is an estimate, never a measurement, and must be shown as one.
 */
enum class Metric(
    val tint: Color,
    val accent: Color,
    val chart: Color,
    val icon: ImageVector,
    val mutedTint: Color,
    val mutedAccent: Color,
    val mutedChart: Color,
) {
    TEMPERATURE(Color(0xFFF6E7DF), Color(0xFFB4532A), Color(0xFFB4532A), LucideIcons.Thermometer, Color(0xFFE3D7D1), Color(0xFF795444), Color(0xFF6F5043)),
    PH(Color(0xFFE7ECEC), Color(0xFF4B6A7A), Color(0xFF2563EB), LucideIcons.FlaskConical, Color(0xFFD7DBDB), Color(0xFF4B575D), Color(0xFF495F91)),
    BRIX(Color(0xFFE4EFE8), Color(0xFF1F7A4F), Color(0xFF0F8A7C), LucideIcons.Droplet, Color(0xFFD5DED8), Color(0xFF305242), Color(0xFF2A514C)),
    ABV(Color(0xFFF7E7E5), Color(0xFFC8372D), Color(0xFFC8372D), LucideIcons.Wine, Color(0xFFE5D7D5), Color(0xFF864E4A), Color(0xFF7B4C49)),
    ;

    fun tint(muted: Boolean) = if (muted) mutedTint else tint

    fun accent(muted: Boolean) = if (muted) mutedAccent else accent

    fun chart(muted: Boolean) = if (muted) mutedChart else chart
}
