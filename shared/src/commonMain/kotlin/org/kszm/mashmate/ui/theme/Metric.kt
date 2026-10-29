package org.kszm.mashmate.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import org.kszm.mashmate.ui.icons.LucideIcons

/**
 * The values shown per sample, each with its own colours: [tint] fills its tiles, [accent] colours its icon,
 * and [chart] draws its line. ABV is an estimate, never a measurement, and must be shown as one.
 */
enum class Metric(val tint: Color, val accent: Color, val chart: Color, val icon: ImageVector) {
    TEMPERATURE(Color(0xFFF6E7DF), Color(0xFFB4532A), Color(0xFFB4532A), LucideIcons.Thermometer),
    PH(Color(0xFFE7ECEC), Color(0xFF4B6A7A), Color(0xFF2563EB), LucideIcons.FlaskConical),
    BRIX(Color(0xFFE4EFE8), Color(0xFF1F7A4F), Color(0xFF0F8A7C), LucideIcons.Droplet),
    ABV(Color(0xFFF7E7E5), Color(0xFFC8372D), Color(0xFFC8372D), LucideIcons.Wine),
}
