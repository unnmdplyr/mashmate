package org.kszm.mashmate.ui.barrel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.kszm.mashmate.domain.Barrel
import org.kszm.mashmate.ui.components.CircleIconButton
import org.kszm.mashmate.ui.components.MashCard
import org.kszm.mashmate.ui.components.SectionLabel
import org.kszm.mashmate.ui.format.Formats
import org.kszm.mashmate.ui.format.rememberTimeZone
import org.kszm.mashmate.ui.icons.LucideIcons
import org.kszm.mashmate.ui.theme.Metric

/** One barrel: its details, and Edit and Delete in the ⋮ menu. Its samples come in step 18. */
@Composable
fun BarrelScreen(
    barrelId: String,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    viewModel: BarrelViewModel = koinViewModel { parametersOf(barrelId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.gone) {
        if (state.gone) onBack()
    }
    val barrel = state.barrel ?: return
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 16.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            CircleIconButton(LucideIcons.ArrowLeft, "Back", onClick = onBack)
            Text(
                barrel.name,
                Modifier.weight(1f),
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            BarrelMenu(onEdit = onEdit, onDelete = { confirmDelete = true })
        }
        BarrelDetails(barrel, Modifier.padding(horizontal = 4.dp, vertical = 8.dp))

        SectionLabel("Samples · ${state.sampleCount}", Modifier.padding(start = 4.dp, top = 12.dp))
        // Step 18 replaces this with the latest values, the chart and the sample list.
        MashCard(Modifier.fillMaxWidth()) {
            Text(
                "The samples will be listed here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (confirmDelete) {
        DeleteBarrelDialog(
            barrel.name,
            state.sampleCount,
            onConfirm = {
                confirmDelete = false
                viewModel.delete()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun BarrelMenu(onEdit: () -> Unit, onDelete: () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    Box {
        CircleIconButton(LucideIcons.EllipsisVertical, "Edit or delete barrel", onClick = { open = true })
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text("Edit") }, onClick = { open = false; onEdit() })
            DropdownMenuItem(
                text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                onClick = { open = false; onDelete() },
            )
        }
    }
}

/** Fruit and volume as chips, the date it was added, and its note. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BarrelDetails(barrel: Barrel, modifier: Modifier = Modifier) {
    val timeZone = rememberTimeZone()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            barrel.fruitType?.let { DetailChip(it, Metric.BRIX.tint) }
            barrel.volumeLiters?.let { DetailChip(Formats.liters(it), Metric.PH.tint) }
            Text(
                "Added ${Formats.date(barrel.addedAt, timeZone)}, ${Formats.time(barrel.addedAt, timeZone)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        barrel.note?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
    }
}

@Composable
private fun DetailChip(text: String, color: Color) {
    Surface(shape = CircleShape, color = color, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
        Text(
            text.uppercase(),
            Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        )
    }
}

/**
 * Asks before deleting, and says how many samples go with the barrel. The barrel's name stands out from "Delete"
 * in the title, in red, so it is clear what is being deleted.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeleteBarrelDialog(name: String, sampleCount: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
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
                        append("Delete ")
                        withStyle(SpanStyle(color = colors.error)) { append("\u201C$name\u201D") }
                        append("?")
                    },
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(deleteMessage(sampleCount), style = MaterialTheme.typography.bodyMedium)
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

/** "The barrel and all of its **13 samples** will be deleted. …", with the count in bold. */
private fun deleteMessage(sampleCount: Int) = buildAnnotatedString {
    val bold = SpanStyle(fontWeight = FontWeight.SemiBold)
    when (sampleCount) {
        0 -> append("The barrel will be deleted. It has no samples.")
        1 -> {
            append("The barrel and its ")
            withStyle(bold) { append("1 sample") }
            append(" will be deleted.")
        }
        else -> {
            append("The barrel and all of its ")
            withStyle(bold) { append("$sampleCount samples") }
            append(" will be deleted.")
        }
    }
    append(" This cannot be undone.")
}
