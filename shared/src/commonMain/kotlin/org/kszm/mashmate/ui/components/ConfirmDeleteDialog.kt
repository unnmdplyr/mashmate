package org.kszm.mashmate.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import org.kszm.mashmate.ui.icons.LucideIcons
import org.kszm.mashmate.ui.theme.Metric

/**
 * Asks before deleting something, with a trash icon. The title is [prefix] followed by [subject] in red and in
 * quotes, e.g. Delete “Plum 1”?, so it is clear what is being deleted. Cancel and Delete sit side by side.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfirmDeleteDialog(
    subject: String,
    message: AnnotatedString,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    prefix: String = "Delete ",
) {
    val colors = MaterialTheme.colorScheme
    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline),
            shadowElevation = 8.dp,
        ) {
            Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 26.dp, bottom = 22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Surface(
                    Modifier.size(52.dp),
                    shape = CircleShape,
                    color = Metric.ABV.tint,
                    contentColor = colors.error,
                    border = BorderStroke(1.dp, colors.outline),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(LucideIcons.Trash, contentDescription = null, Modifier.size(24.dp))
                    }
                }
                Text(
                    buildAnnotatedString {
                        append(prefix)
                        withStyle(SpanStyle(color = colors.error)) { append("“$subject”") }
                        append("?")
                    },
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(message, style = MaterialTheme.typography.bodyMedium)
                Row(
                    Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                ) {
                    FilledTonalButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                        border = BorderStroke(1.dp, colors.outline),
                    ) { Text("Cancel") }
                    Button(
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.error, contentColor = colors.onError),
                    ) { Text("Delete") }
                }
            }
        }
    }
}
