package org.kszm.mashmate.ui.theme

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/** The colours of the UI mockup: a warm off-white ground, dark green ink and accents, 1 dp dark outlines. */
object MashColors {
    val Background = Color(0xFFF2F2EE)
    val Surface = Color(0xFFFFFFFF)
    /** Secondary buttons, unselected chips, the segmented control's track. */
    val SurfaceMuted = Color(0xFFE3E3DD)
    /** Main buttons, the add button, the bottom bar, selected chips. */
    val Primary = Color(0xFF14342B)
    /** Text and outlines. */
    val Ink = Color(0xFF1A2E27)
    /** Secondary text and section labels. */
    val InkMuted = Color(0xFF4F5F58)
    val TileLabel = Color(0xFF3A4741)
    val Divider = Color(0xFFC9CCC6)
    val ChartGrid = Color(0xFFD5D8D1)
    /** Secondary text on [Primary]. */
    val OnPrimaryMuted = Color(0xFFD5E0DA)
    /** The blue-grey info banners. */
    val Info = Color(0xFF4A6B7B)
    val Error = Color(0xFFB42318)
    val ErrorContainer = Color(0xFFFBEAE8)
    /** A closed barrel's screen background, darker than an open one's [Background]. */
    val ClosedPage = Color(0xFFE8E8E1)
    /** The cards on a closed barrel's screen, off-white instead of [Surface]. */
    val ClosedSurface = Color(0xFFF7F7F3)
    /** A closed barrel's banner, and its card on Home. */
    val ClosedBanner = Color(0xFFDCDCD5)
    /** The softer outline of a closed barrel's cards and tiles. */
    val ClosedOutline = Color(0xFF8A918C)
    /** The selected chart toggle on a closed barrel, instead of the dark green. */
    val ClosedSelected = Color(0xFF3A4741)
    /** Behind a check mark: a finished export or import. */
    val SuccessContainer = Color(0xFFE3F0E8)
}

/** Material 3 roles mapped onto [MashColors]; light only for now. */
internal val MashColorScheme = lightColorScheme(
    primary = MashColors.Primary,
    onPrimary = Color.White,
    secondaryContainer = MashColors.SurfaceMuted,
    onSecondaryContainer = MashColors.Ink,
    background = MashColors.Background,
    onBackground = MashColors.Ink,
    surface = MashColors.Surface,
    onSurface = MashColors.Ink,
    surfaceVariant = MashColors.SurfaceMuted,
    onSurfaceVariant = MashColors.InkMuted,
    surfaceContainerLow = MashColors.Background,
    surfaceContainer = MashColors.Surface,
    surfaceContainerHigh = MashColors.Surface,
    outline = MashColors.Ink,
    outlineVariant = MashColors.Divider,
    error = MashColors.Error,
    onError = Color.White,
    errorContainer = MashColors.ErrorContainer,
    onErrorContainer = MashColors.Error,
)
