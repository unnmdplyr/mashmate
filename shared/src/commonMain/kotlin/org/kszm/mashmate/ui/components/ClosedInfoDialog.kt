package org.kszm.mashmate.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import org.kszm.mashmate.ui.icons.LucideIcons
import org.kszm.mashmate.ui.theme.MashColors

/** Explains what a closed barrel is, from the info icons on Home's Closed row, the closed banner and the close dialog. */
@Composable
fun ClosedInfoDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(LucideIcons.Lock, contentDescription = null, tint = MashColors.TileLabel) },
        title = { Text("Closed barrel", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Text(
                "Close a barrel when its mash is finished: distilled, thrown away, or whatever you note.\n\n" +
                    "A closed barrel is read only: no samples can be added, changed or deleted, and the barrel cannot " +
                    "be edited. Deleting the whole barrel stays possible.\n\n" +
                    "To change anything, reopen it from the barrel's ⋮ menu. Its closing date and note are kept for the " +
                    "next time you close it.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = { Button(onClick = onDismiss) { Text("OK") } },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.extraLarge,
    )
}
