package org.kszm.mashmate.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.kszm.mashmate.ui.format.Formats
import org.kszm.mashmate.ui.icons.LucideIcons
import kotlin.time.Instant

/** A date and a time side by side, e.g. when a barrel was added; each opens its picker. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateTimeFields(dateLabel: String, timeLabel: String, value: Instant, timeZone: TimeZone, onChange: (Instant) -> Unit) {
    var picking by rememberSaveable { mutableStateOf<String?>(null) }
    val local = value.toLocalDateTime(timeZone)

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PickerButton(dateLabel, LucideIcons.Calendar, Formats.date(value, timeZone), Modifier.weight(1f)) { picking = "date" }
        PickerButton(timeLabel, LucideIcons.Clock, Formats.time(value, timeZone), Modifier.weight(1f)) { picking = "time" }
    }

    when (picking) {
        "date" -> DatePickDialog(value, timeZone, onChange, onClose = { picking = null })
        "time" -> {
            val state = rememberTimePickerState(initialHour = local.hour, initialMinute = local.minute, is24Hour = true)
            AlertDialog(
                onDismissRequest = { picking = null },
                confirmButton = {
                    TextButton(onClick = {
                        onChange(LocalDateTime(local.date, LocalTime(state.hour, state.minute)).toInstant(timeZone))
                        picking = null
                    }) { Text("OK") }
                },
                dismissButton = { TextButton(onClick = { picking = null }) { Text("Cancel") } },
                text = { TimePicker(state) },
                containerColor = MaterialTheme.colorScheme.surface,
            )
        }
    }
}

/** A date alone, e.g. when a barrel was closed; picking a day keeps [value]'s time of day. [hint] is a line under it. */
@Composable
fun DateField(label: String, value: Instant, timeZone: TimeZone, onChange: (Instant) -> Unit, modifier: Modifier = Modifier, hint: String? = null) {
    var picking by rememberSaveable { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        PickerButton(label, LucideIcons.Calendar, Formats.date(value, timeZone), Modifier.fillMaxWidth()) { picking = true }
        if (hint != null) {
            Text(hint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (picking) DatePickDialog(value, timeZone, onChange, onClose = { picking = false })
}

/** The calendar for [value]'s day; the chosen day keeps its time of day. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePickDialog(value: Instant, timeZone: TimeZone, onChange: (Instant) -> Unit, onClose: () -> Unit) {
    val local = value.toLocalDateTime(timeZone)
    // The date picker works with UTC midnights.
    val state = rememberDatePickerState(initialSelectedDateMillis = local.date.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds())
    DatePickerDialog(
        onDismissRequest = onClose,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { millis ->
                    val date = Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC).date
                    onChange(LocalDateTime(date, local.time).toInstant(timeZone))
                }
                onClose()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } },
    ) { DatePicker(state) }
}

@Composable
private fun PickerButton(label: String, icon: ImageVector, value: String, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        Surface(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.small,
            color = colors.background,
            border = BorderStroke(1.dp, colors.outline),
        ) {
            Row(
                Modifier.heightIn(min = 48.dp).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(icon, contentDescription = null, Modifier.size(18.dp))
                Text(value, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
