package org.kszm.mashmate.ui.barrel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.kszm.mashmate.domain.Barrel
import org.kszm.mashmate.domain.Field
import org.kszm.mashmate.domain.ValidationError
import org.kszm.mashmate.ui.components.CircleIconButton
import org.kszm.mashmate.ui.components.MashTextField
import org.kszm.mashmate.ui.format.Formats
import org.kszm.mashmate.ui.format.rememberTimeZone
import org.kszm.mashmate.ui.icons.LucideIcons
import kotlin.time.Instant

/** Add a barrel to a year, or edit one. Closes itself when saved. */
@Composable
fun BarrelFormScreen(
    mode: BarrelFormMode,
    contentPadding: PaddingValues,
    onClose: () -> Unit,
    viewModel: BarrelFormViewModel = koinViewModel { parametersOf(mode) },
) {
    val form by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(form.done) {
        if (form.done) onClose()
    }
    val timeZone = rememberTimeZone()

    Column(
        Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 16.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            CircleIconButton(LucideIcons.ArrowLeft, "Back", onClick = onClose)
            Text(
                if (mode is BarrelFormMode.New) "New barrel" else "Edit barrel",
                style = MaterialTheme.typography.headlineMedium,
            )
        }
        if (form.loading) return@Column

        MashTextField(
            "Name",
            form.name,
            viewModel::onNameChange,
            maxLength = Barrel.NAME_MAX_LENGTH,
            error = if (form.duplicateName) "This year already has a barrel with this name." else form.errors[Field.NAME]?.message(),
            placeholder = "e.g. Plum 1",
        )
        MashTextField(
            "Description (optional)",
            form.note,
            viewModel::onNoteChange,
            maxLength = Barrel.NOTE_MAX_LENGTH,
            error = form.errors[Field.NOTE]?.message(),
            placeholder = "e.g. Bistrica plums, destoned",
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MashTextField(
                "Fruit type (optional)",
                form.fruitType,
                viewModel::onFruitTypeChange,
                Modifier.weight(3f),
                maxLength = Barrel.FRUIT_TYPE_MAX_LENGTH,
                error = form.errors[Field.FRUIT_TYPE]?.message(),
                placeholder = "e.g. Plum",
            )
            MashTextField(
                "Volume",
                form.volume,
                viewModel::onVolumeChange,
                Modifier.weight(2f),
                hint = "1–1000, optional",
                error = form.errors[Field.VOLUME_LITERS]?.message(),
                suffix = "L",
                keyboardType = KeyboardType.Number,
            )
        }
        AddedAtFields(form.addedAt, timeZone, viewModel::onAddedAtChange)

        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilledTonalButton(onClick = onClose, Modifier.weight(1f).heightIn(min = 52.dp)) { Text("Cancel") }
            Button(onClick = viewModel::save, Modifier.weight(1f).heightIn(min = 52.dp), enabled = !form.saving) { Text("Save") }
        }
    }
}

private fun ValidationError.message() = when (this) {
    is ValidationError.Required -> "Required."
    is ValidationError.TooLong -> "At most $maxLength characters."
    is ValidationError.OutOfRange -> "Whole liters from ${min.toInt()} to ${max.toInt()}."
    ValidationError.NothingMeasured -> null
}

/** The date and the time the barrel was added, each opening its picker. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddedAtFields(addedAt: Instant, timeZone: TimeZone, onChange: (Instant) -> Unit) {
    var picking by rememberSaveable { mutableStateOf<String?>(null) }
    val local = addedAt.toLocalDateTime(timeZone)

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PickerButton("Added on", LucideIcons.Calendar, Formats.date(addedAt, timeZone), Modifier.weight(1f)) { picking = "date" }
        PickerButton("At", LucideIcons.Clock, Formats.time(addedAt, timeZone), Modifier.weight(1f)) { picking = "time" }
    }

    when (picking) {
        "date" -> {
            // The date picker works with UTC midnights.
            val state = rememberDatePickerState(initialSelectedDateMillis = local.date.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds())
            DatePickerDialog(
                onDismissRequest = { picking = null },
                confirmButton = {
                    TextButton(onClick = {
                        state.selectedDateMillis?.let { millis ->
                            val date = Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC).date
                            onChange(LocalDateTime(date, local.time).toInstant(timeZone))
                        }
                        picking = null
                    }) { Text("OK") }
                },
                dismissButton = { TextButton(onClick = { picking = null }) { Text("Cancel") } },
            ) { DatePicker(state) }
        }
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
