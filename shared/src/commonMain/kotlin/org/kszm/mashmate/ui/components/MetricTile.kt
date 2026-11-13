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
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.kszm.mashmate.ui.icons.LucideIcons
import org.kszm.mashmate.ui.theme.MashColors
import org.kszm.mashmate.ui.theme.Metric

/**
 * A coloured tile with one value: compact in a row of four on a barrel card, large in the 2×2 grid
 * of the barrel screen. A missing [value] shows as a dash. [footnote] is an optional small line under a large
 * tile's value. With [onInfo], an info icon follows the label and tapping the tile calls it (used for the ABV,
 * which must be shown as an estimate). A [muted] tile is grey, for a closed barrel.
 */
@Composable
fun MetricTile(
    metric: Metric,
    label: String,
    value: String?,
    modifier: Modifier = Modifier,
    large: Boolean = false,
    footnote: String? = null,
    onInfo: (() -> Unit)? = null,
    muted: Boolean = false,
) {
    val typography = MaterialTheme.typography
    val shape = if (large) MaterialTheme.shapes.medium else MaterialTheme.shapes.small
    val border = BorderStroke(1.dp, if (muted) MashColors.ClosedOutline else MaterialTheme.colorScheme.outline)
    val tint = if (muted) MashColors.ClosedTile else metric.tint
    val content: @Composable () -> Unit = {
        Column(
            Modifier.padding(if (large) 16.dp else 9.dp),
            verticalArrangement = Arrangement.spacedBy(if (large) 6.dp else 3.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (large) 6.dp else 4.dp)) {
                Icon(metric.icon, contentDescription = null, Modifier.size(if (large) 18.dp else 13.dp), tint = if (muted) MashColors.InkMuted else metric.accent)
                Text(
                    label,
                    Modifier.weight(1f, fill = false),
                    style = if (large) typography.bodyMedium else typography.labelSmall,
                    color = if (large) MashColors.Ink else MashColors.TileLabel,
                    maxLines = 1,
                )
                if (onInfo != null) {
                    Icon(LucideIcons.Info, contentDescription = null, Modifier.size(if (large) 16.dp else 12.dp), tint = MashColors.TileLabel)
                }
            }
            Text(
                value ?: "—",
                style = if (large) typography.headlineLarge else typography.titleSmall,
                color = if (muted) MashColors.TileLabel else MashColors.Ink,
                maxLines = 1,
            )
            if (footnote != null) {
                Text(footnote, style = typography.labelSmall, color = MashColors.TileLabel)
            }
        }
    }
    if (onInfo == null) {
        Surface(modifier, shape = shape, color = tint, border = border, content = content)
    } else {
        Surface(
            onClick = onInfo,
            modifier = modifier.semantics { onClick(label = "About the $label value") { onInfo(); true } },
            shape = shape,
            color = tint,
            border = border,
            content = content,
        )
    }
}
