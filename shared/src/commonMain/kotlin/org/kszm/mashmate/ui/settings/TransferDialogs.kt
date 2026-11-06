package org.kszm.mashmate.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import org.kszm.mashmate.transfer.ExportSummary
import org.kszm.mashmate.transfer.ImportCounts
import org.kszm.mashmate.ui.icons.LucideIcons
import org.kszm.mashmate.ui.theme.MashColors

/** The progress, result and error dialogs of an export or import; an export's success is the [ExportedBar] instead. */
@Composable
fun TransferDialogs(status: TransferStatus, onDismiss: () -> Unit) {
    when (status) {
        is TransferStatus.Exporting -> BusyDialog("Exporting…", "All years, barrels and samples are written to the file.")
        is TransferStatus.Importing -> BusyDialog("Importing…", "Nothing changes until the whole file is checked.")
        is TransferStatus.Imported -> ImportedDialog(status, onDismiss)
        is TransferStatus.ImportFailed -> ImportFailedDialog(ImportErrorText.of(status.error), onDismiss)
        is TransferStatus.FileFailed -> FileFailedDialog(status.writing, onDismiss)
        TransferStatus.Idle, is TransferStatus.Exported -> Unit
    }
}

/** No buttons and no dismissing: an all-or-nothing import cannot usefully be stopped halfway. */
@Composable
private fun BusyDialog(title: String, text: String) {
    TransferDialog(
        onDismiss = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        badge = { CircularProgressIndicator(Modifier.size(52.dp), strokeWidth = 5.dp) },
        title = title,
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ImportedDialog(status: TransferStatus.Imported, onDismiss: () -> Unit) {
    val (name, summary) = status.result
    TransferDialog(
        onDismiss = onDismiss,
        badge = { IconBadge(LucideIcons.Check, MashColors.SuccessContainer, MaterialTheme.colorScheme.primary) },
        title = "Import complete",
        buttons = { OkButton(onDismiss) },
    ) {
        Text(
            "${name?.let { "“$it”" } ?: "The CSV files"} ${if (name == null) "were" else "was"} merged with the data on this phone.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Column {
            CountsRow("", "Added", "Updated", "Same", header = true)
            HorizontalDivider(color = MashColors.Divider)
            // Years are never changed by an import, so they have no updated count.
            CountsRow("Years", summary.years, updated = false)
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
            CountsRow("Barrels", summary.barrels)
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
            CountsRow("Samples", summary.samples)
        }
    }
}

@Composable
private fun CountsRow(label: String, counts: ImportCounts, updated: Boolean = true) =
    CountsRow(label, "${counts.added}", if (updated) "${counts.updated}" else "–", "${counts.unchanged}")

@Composable
private fun CountsRow(label: String, added: String, updated: String, same: String, header: Boolean = false) {
    val style = if (header) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodyMedium
    val color = if (header) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(label, Modifier.weight(1.3f), style = style, color = color)
        for (value in listOf(added, updated, same)) {
            Text(if (header) value.uppercase() else value, Modifier.weight(1f), style = style, color = color, textAlign = TextAlign.End)
        }
    }
}

@Composable
private fun ImportFailedDialog(error: ImportErrorText, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    TransferDialog(
        onDismiss = onDismiss,
        badge = { IconBadge(LucideIcons.CircleAlert, MashColors.ErrorContainer, colors.error) },
        title = "Nothing was imported",
        buttons = { OkButton(onDismiss) },
    ) {
        Surface(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MashColors.ErrorContainer,
            contentColor = colors.onSurface,
            border = BorderStroke(1.dp, colors.outline),
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                error.where?.let { Text(it.uppercase(), style = MaterialTheme.typography.labelMedium, color = colors.error) }
                Text(error.what, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Text("The data on this phone is unchanged. Fix the file and import it again.", style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun FileFailedDialog(writing: Boolean, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    TransferDialog(
        onDismiss = onDismiss,
        badge = { IconBadge(LucideIcons.CircleAlert, MashColors.ErrorContainer, colors.error) },
        title = if (writing) "Export failed" else "Import failed",
        buttons = { OkButton(onDismiss) },
    ) {
        Text(
            if (writing) "The file could not be written. Try another place, e.g. a folder in Documents."
            else "The file could not be read. Nothing was imported.",
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/**
 * The dark bar over the bottom of Settings after an export: where it went and what it holds.
 * It closes itself after a few seconds, or with its ✕.
 */
@Composable
fun ExportedBar(status: TransferStatus.Exported, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    LaunchedEffect(status) {
        delay(8_000)
        onDismiss()
    }
    Surface(
        modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.onSurface,
        contentColor = Color.White,
        shadowElevation = 8.dp,
    ) {
        Row(
            Modifier.padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(Modifier.size(36.dp), shape = CircleShape, color = MashColors.SuccessContainer, contentColor = MaterialTheme.colorScheme.primary) {
                Box(contentAlignment = Alignment.Center) { Icon(LucideIcons.Check, contentDescription = null, Modifier.size(20.dp)) }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                val where = if (status.format == TransferFormat.CSV) "folder ${status.result.name}" else status.result.name
                Text("Exported to $where", style = MaterialTheme.typography.bodyMedium)
                Text(status.result.summary.text(), style = MaterialTheme.typography.bodySmall, color = MashColors.OnPrimaryMuted)
            }
            IconButton(onClick = onDismiss) {
                Icon(LucideIcons.X, contentDescription = "Dismiss", Modifier.size(18.dp))
            }
        }
    }
}

/** "2 years · 5 barrels · 48 samples". */
internal fun ExportSummary.text(): String =
    listOf(count(years, "year"), count(barrels, "barrel"), count(samples, "sample")).joinToString(" · ")

private fun count(n: Int, noun: String) = if (n == 1) "1 $noun" else "$n ${noun}s"

/** The dialog frame shared with the delete confirmation's look: a round badge, a title, the content, buttons at the end. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransferDialog(
    onDismiss: () -> Unit,
    badge: @Composable () -> Unit,
    title: String,
    properties: DialogProperties = DialogProperties(),
    buttons: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    BasicAlertDialog(onDismissRequest = onDismiss, properties = properties) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline),
            shadowElevation = 8.dp,
        ) {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(start = 24.dp, end = 24.dp, top = 26.dp, bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                badge()
                Text(title, style = MaterialTheme.typography.headlineSmall)
                content()
                if (buttons != null) {
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.End) { buttons() }
                }
            }
        }
    }
}

@Composable
private fun IconBadge(icon: ImageVector, container: Color, tint: Color) {
    Surface(
        Modifier.size(52.dp),
        shape = CircleShape,
        color = container,
        contentColor = tint,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = null, Modifier.size(24.dp)) }
    }
}

@Composable
private fun OkButton(onClick: () -> Unit) {
    Button(onClick = onClick, Modifier.widthIn(min = 120.dp).heightIn(min = 50.dp)) { Text("OK") }
}
