package org.kszm.mashmate.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

/** small = text fields and small tiles, medium = big tiles, large = cards, extraLarge = the top of bottom sheets. */
internal val MashShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** The app's look, taken from the HTML mockup. Light only; a dark theme is a later option. */
@Composable
fun MashMateTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = MashColorScheme, typography = mashTypography(), shapes = MashShapes, content = content)
}
