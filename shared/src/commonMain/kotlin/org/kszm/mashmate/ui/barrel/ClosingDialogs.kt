package org.kszm.mashmate.ui.barrel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlinx.datetime.TimeZone
import org.kszm.mashmate.domain.Barrel
import org.kszm.mashmate.ui.components.AbvInfoDialog
import org.kszm.mashmate.ui.components.ClosedInfoDialog
import org.kszm.mashmate.ui.components.DateField
import org.kszm.mashmate.ui.components.MashTextField
import org.kszm.mashmate.ui.format.Formats
import org.kszm.mashmate.ui.icons.LucideIcons
import org.kszm.mashmate.ui.theme.MashColors
import kotlin.time.Instant

/**
 * Asks for the closing date and an optional note before closing [barrel]. [draft] fills them in: the stored date and
 * note of an earlier closing, otherwise today. [summary] shows where the barrel stands, if it has samples.
 */
@Composable
fun CloseBarrelDialog(
    barrel: Barrel,
    summary: BarrelSummary,
    draft: ClosingDraft,
    timeZone: TimeZone,
    onConfirm: (closedAt: Instant, note: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var closedAt by rememberSaveable { mutableStateOf(draft.closedAt.toEpochMilliseconds()) }
    var note by rememberSaveable { mutableStateOf(draft.note) }
    var showClosedInfo by rememberSaveable { mutableStateOf(false) }
    var showAbvInfo by rememberSaveable { mutableStateOf(false) }

    ClosingDialogFrame(
        icon = LucideIcons.Lock,
        title = "Close “${barrel.name}”?",
        onInfo = { showClosedInfo = true },
        onDismiss = onDismiss,
        confirmLabel = "Close barrel",
        onConfirm = { onConfirm(Instant.fromEpochMilliseconds(closedAt), note) },
    ) {
        summary.lastSampleAt?.let { last ->
            SummaryBox(
                listOfNotNull(
                    SummaryLine("Last sample", Formats.dateTime(last, timeZone)),
                    summary.brix?.let { SummaryLine("Sugar", "${Formats.brix(it)} °Bx") },
                    summary.abv?.let { SummaryLine("ABV est.", Formats.abv(it), onInfo = { showAbvInfo = true }) },
                ),
            )
        }
        DateField(
            "Closed on",
            Instant.fromEpochMilliseconds(closedAt),
            timeZone,
            onChange = { closedAt = it.toEpochMilliseconds() },
            hint = "Today, or the date it was last closed",
        )
        MashTextField(
            "Note",
            note,
            onValueChange = { note = it.take(Barrel.CLOSED_NOTE_MAX_LENGTH) },
            maxLength = Barrel.CLOSED_NOTE_MAX_LENGTH,
            hint = "Optional",
            placeholder = "e.g. Distilled, thrown away",
        )
        Text(
            buildAnnotatedString {
                append("Its samples can ")
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append("no longer be added, changed or deleted") }
                append(" until you reopen it. You can still delete the whole barrel.")
            },
            style = MaterialTheme.typography.bodySmall,
        )
    }
    if (showClosedInfo) ClosedInfoDialog(onDismiss = { showClosedInfo = false })
    if (showAbvInfo) AbvInfoDialog(onDismiss = { showAbvInfo = false })
}

/** Confirms reopening [barrel]; its closing date and note stay for the next closing. */
@Composable
fun ReopenBarrelDialog(barrel: Barrel, timeZone: TimeZone, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ClosingDialogFrame(
        icon = LucideIcons.LockOpen,
        title = "Reopen “${barrel.name}”?",
        onDismiss = onDismiss,
        confirmLabel = "Reopen",
        onConfirm = onConfirm,
    ) {
        Text("Samples can be added, changed and deleted again, and the barrel can be edited.", style = MaterialTheme.typography.bodyMedium)
        val date = barrel.closedAt?.let { " (${Formats.date(it, timeZone)})" }.orEmpty()
        Text(
            "The closing date$date and note are kept and offered again when you close it.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The delete confirmation's look: a round badge, the title (with an optional ⓘ), the content, Cancel and the action. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClosingDialogFrame(
    icon: ImageVector,
    title: String,
    onDismiss: () -> Unit,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onInfo: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    BasicAlertDialog(onDismissRequest = onDismiss, modifier = Modifier.imePadding()) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = colors.surface, border = BorderStroke(1.dp, colors.outline), shadowElevation = 8.dp) {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(start = 24.dp, end = 24.dp, top = 26.dp, bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    Modifier.size(52.dp),
                    shape = CircleShape,
                    color = colors.surfaceVariant,
                    contentColor = MashColors.TileLabel,
                    border = BorderStroke(1.dp, colors.outline),
                ) {
                    Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = null, Modifier.size(24.dp)) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.headlineSmall)
                    if (onInfo != null) {
                        IconButton(onClick = onInfo) {
                            Icon(LucideIcons.Info, contentDescription = "What does closed mean?", Modifier.size(20.dp), tint = MashColors.InkMuted)
                        }
                    }
                }
                content()
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilledTonalButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                        border = BorderStroke(1.dp, colors.outline),
                    ) { Text("Cancel") }
                    // Less side padding than usual, so "Close barrel" stays on one line on a narrow phone.
                    Button(
                        onClick = onConfirm,
                        modifier = Modifier.weight(1.4f).heightIn(min = 50.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                    ) { Text(confirmLabel, maxLines = 1) }
                }
            }
        }
    }
}

private class SummaryLine(val label: String, val value: String, val onInfo: (() -> Unit)? = null)

/** Where the barrel stands, in label–value lines; a line with an ⓘ explains its value. */
@Composable
private fun SummaryBox(lines: List<SummaryLine>) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MashColors.Divider)) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 2.dp)) {
            lines.forEachIndexed { i, line ->
                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(line.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    line.onInfo?.let { onInfo ->
                        IconButton(onClick = onInfo, Modifier.size(32.dp)) {
                            Icon(LucideIcons.Info, contentDescription = "About the ABV estimate", Modifier.size(14.dp), tint = MashColors.InkMuted)
                        }
                    }
                    Text(line.value, Modifier.weight(1f).padding(start = 8.dp), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End)
                }
            }
        }
    }
}
