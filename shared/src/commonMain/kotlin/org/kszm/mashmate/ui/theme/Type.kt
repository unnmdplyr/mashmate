package org.kszm.mashmate.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.Font
import org.kszm.mashmate.resources.Res
import org.kszm.mashmate.resources.bricolage_grotesque
import org.kszm.mashmate.resources.ibm_plex_mono_medium
import org.kszm.mashmate.resources.ibm_plex_mono_regular
import org.kszm.mashmate.resources.ibm_plex_mono_semibold

/**
 * Headings and big numbers use Bricolage Grotesque, everything else IBM Plex Mono (both SIL OFL 1.1, bundled).
 * Bricolage Grotesque is a variable font, so each weight is set as a variation of the one file.
 */
@Composable
private fun headingFamily() = FontFamily(
    Font(Res.font.bricolage_grotesque, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(Res.font.bricolage_grotesque, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
)

@Composable
private fun bodyFamily() = FontFamily(
    Font(Res.font.ibm_plex_mono_regular, FontWeight.Normal),
    Font(Res.font.ibm_plex_mono_medium, FontWeight.Medium),
    Font(Res.font.ibm_plex_mono_semibold, FontWeight.SemiBold),
)

/**
 * The sizes come from the mockup: display = screen title, headlineLarge = big tile value, headlineMedium = screen
 * title on detail screens, headlineSmall = sheet title, titleLarge = barrel name, titleMedium = card heading,
 * titleSmall = small tile value. labelMedium is for section labels, which are written in upper case.
 */
@Composable
internal fun mashTypography(): Typography {
    val heading = headingFamily()
    val body = bodyFamily()
    fun heading(size: Int, lineHeight: Double = 1.2) =
        TextStyle(fontFamily = heading, fontWeight = FontWeight.Bold, fontSize = size.sp, lineHeight = (size * lineHeight).sp)
    fun body(size: Int, weight: FontWeight = FontWeight.Normal, lineHeight: Double = 1.5, letterSpacing: Double = 0.0) =
        TextStyle(
            fontFamily = body,
            fontWeight = weight,
            fontSize = size.sp,
            lineHeight = (size * lineHeight).sp,
            letterSpacing = letterSpacing.em,
        )
    return Typography(
        displayLarge = heading(48),
        displayMedium = heading(40),
        displaySmall = heading(34).copy(letterSpacing = (-0.01).em),
        headlineLarge = heading(30),
        headlineMedium = heading(28),
        headlineSmall = heading(26),
        titleLarge = heading(22, lineHeight = 1.1),
        titleMedium = heading(18),
        titleSmall = heading(17),
        bodyLarge = body(16),
        bodyMedium = body(14),
        bodySmall = body(12),
        labelLarge = body(15, FontWeight.Medium, lineHeight = 1.3),
        labelMedium = body(12, FontWeight.Medium, lineHeight = 1.3, letterSpacing = 0.14),
        labelSmall = body(11, lineHeight = 1.3),
    )
}
