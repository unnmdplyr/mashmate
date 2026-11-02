package org.kszm.mashmate.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import org.kszm.mashmate.ui.icons.LucideIcons
import org.kszm.mashmate.ui.theme.Metric

/** Explains, wherever an ABV value is shown, that it is an estimate and how reliable it is. */
@Composable
fun AbvInfoDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(LucideIcons.Info, contentDescription = null, tint = Metric.ABV.accent) },
        title = { Text("Estimated, not measured", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Text(
                "The alcohol content is calculated from the Brix readings: the barrel's first Brix reading and the " +
                    "newest one, corrected for the refractometer (Terrill formula).\n\n" +
                    "It is less reliable early in fermentation, and works best near the end.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = { Button(onClick = onDismiss) { Text("OK") } },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.extraLarge,
    )
}
