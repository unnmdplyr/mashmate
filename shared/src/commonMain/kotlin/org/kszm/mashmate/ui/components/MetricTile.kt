package org.kszm.mashmate.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.kszm.mashmate.ui.theme.MashColors
import org.kszm.mashmate.ui.theme.Metric

/**
 * A coloured tile with one value: compact in a row of four on a barrel card, large in the 2×2 grid
 * of the barrel screen. [footnote] is an optional small line under a large tile's value.
 */
@Composable
fun MetricTile(
    metric: Metric,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    large: Boolean = false,
    footnote: String? = null,
) {
    val typography = MaterialTheme.typography
    Surface(
        modifier,
        shape = if (large) MaterialTheme.shapes.medium else MaterialTheme.shapes.small,
        color = metric.tint,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            Modifier.padding(if (large) 16.dp else 9.dp),
            verticalArrangement = Arrangement.spacedBy(if (large) 6.dp else 3.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (large) 6.dp else 4.dp)) {
                Icon(metric.icon, contentDescription = null, Modifier.size(if (large) 18.dp else 13.dp), tint = metric.accent)
                Text(
                    label,
                    style = if (large) typography.bodyMedium else typography.labelSmall,
                    color = if (large) MashColors.Ink else MashColors.TileLabel,
                    maxLines = 1,
                )
            }
            Text(value, style = if (large) typography.headlineLarge else typography.titleSmall, maxLines = 1)
            if (footnote != null) {
                Text(footnote, style = typography.labelSmall, color = MashColors.TileLabel)
            }
        }
    }
}
