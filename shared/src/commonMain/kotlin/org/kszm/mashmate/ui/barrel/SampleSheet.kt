package org.kszm.mashmate.ui.barrel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.datetime.TimeZone
import org.kszm.mashmate.domain.Field
import org.kszm.mashmate.domain.Sample
import org.kszm.mashmate.domain.ValidationError
import org.kszm.mashmate.ui.components.AbvInfoDialog
import org.kszm.mashmate.ui.components.ConfirmDeleteDialog
import org.kszm.mashmate.ui.components.DateTimeFields
import org.kszm.mashmate.ui.components.MashTextField
import org.kszm.mashmate.ui.components.SectionLabel
import org.kszm.mashmate.ui.format.Formats
import org.kszm.mashmate.ui.icons.LucideIcons
import org.kszm.mashmate.ui.theme.MashColors
import org.kszm.mashmate.ui.theme.Metric

/** The bottom sheet for adding or editing a sample of [barrelName]. [samples] are the barrel's, for the ABV preview. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SampleSheet(
    form: SampleForm,
    barrelName: String,
    samples: List<Sample>,
    timeZone: TimeZone,
    editor: SampleEditor,
) {
    var showAbvInfo by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = editor::close,
        // Opens fully; no half-open step.
        sheetState = rememberBottomSheetState(SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            Modifier
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(if (form.sampleId == null) "New sample" else "Edit sample", style = MaterialTheme.typography.headlineSmall)
                SectionLabel(barrelName)
            }

            DateTimeFields("Date", "Time", form.takenAt, timeZone, editor::onTakenAtChange)

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ValueField("Temp", form.temperature, editor::onTemperatureChange, "°C", Metric.TEMPERATURE, Field.TEMPERATURE_C, "−10…50", form, Modifier.weight(1f))
                ValueField("pH", form.ph, editor::onPhChange, null, Metric.PH, Field.PH, "0…14", form, Modifier.weight(1f))
                ValueField("Sugar", form.brix, editor::onBrixChange, "°Bx", Metric.BRIX, Field.BRIX, "0…40", form, Modifier.weight(1f))
            }

            MashTextField(
                "Note",
                form.note,
                editor::onNoteChange,
                maxLength = Sample.NOTE_MAX_LENGTH,
                error = form.errors[Field.NOTE]?.let { "At most ${Sample.NOTE_MAX_LENGTH} characters." },
                placeholder = "e.g. Stirred, cap pushed down",
            )

            if (form.nothingMeasured) {
                Row(
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(LucideIcons.Info, contentDescription = null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                    Text("Enter at least one value or a note.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }

            SampleEditor.previewAbv(form, samples)?.let { (abv, start) ->
                AbvPreview(abv, start, onInfo = { showAbvInfo = true })
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(
                    onClick = editor::close,
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) { Text("Cancel") }
                Button(onClick = editor::save, Modifier.weight(1f).heightIn(min = 52.dp), enabled = !form.saving) { Text("Save") }
            }
            if (form.sampleId != null) {
                // Set a little apart from Cancel / Save, so it does not read as a third choice of that row;
                // only as wide as its icon and text.
                Button(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp).heightIn(min = 52.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Icon(LucideIcons.Trash, contentDescription = null, Modifier.size(20.dp))
                    Text("Delete sample", Modifier.padding(start = 8.dp))
                }
            }
        }
    }

    if (showAbvInfo) AbvInfoDialog(onDismiss = { showAbvInfo = false })
    if (confirmDelete) {
        ConfirmDeleteDialog(
            subject = Formats.dateTime(form.takenAt, timeZone),
            prefix = "Delete the sample of ",
            message = AnnotatedString("This cannot be undone."),
            onConfirm = {
                confirmDelete = false
                editor.delete()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

/** A number field tinted in its metric's colour; its range is the hint, replaced by an error after a failed save. */
@Composable
private fun ValueField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    unit: String?,
    metric: Metric,
    field: Field,
    range: String,
    form: SampleForm,
    modifier: Modifier,
) {
    val error = when {
        field in form.notANumber -> "Not a number"
        form.errors[field] is ValidationError.OutOfRange -> "Range $range"
        else -> null
    }
    MashTextField(
        label,
        value,
        onChange,
        modifier,
        hint = range,
        error = error,
        suffix = unit,
        placeholder = "—",
        keyboardType = KeyboardType.Decimal,
        containerColor = metric.tint,
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

/** "ABV est. 7.6 % (start 18.2 °Bx)" with an info icon; tapping it explains the estimate. */
@Composable
private fun AbvPreview(abv: Double, startBrix: Double, onInfo: () -> Unit) {
    Surface(
        onClick = onInfo,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = Metric.ABV.tint,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Metric.ABV.icon, contentDescription = null, Modifier.size(18.dp), tint = Metric.ABV.accent)
            Text(
                "ABV est. ${Formats.abv(abv)} (start ${Formats.brix(startBrix)} °Bx)",
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
            )
            Icon(LucideIcons.Info, contentDescription = "About the ABV estimate", Modifier.size(18.dp), tint = MashColors.TileLabel)
        }
    }
}
