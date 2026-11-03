package org.kszm.mashmate.ui.barrel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.datetime.TimeZone
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.kszm.mashmate.domain.Barrel
import org.kszm.mashmate.domain.Sample
import org.kszm.mashmate.ui.components.AbvInfoDialog
import org.kszm.mashmate.ui.components.CircleIconButton
import org.kszm.mashmate.ui.components.ConfirmDeleteDialog
import org.kszm.mashmate.ui.components.MashCard
import org.kszm.mashmate.ui.components.MetricTile
import org.kszm.mashmate.ui.components.SectionLabel
import org.kszm.mashmate.ui.format.Formats
import org.kszm.mashmate.ui.format.rememberTimeZone
import org.kszm.mashmate.ui.icons.LucideIcons
import org.kszm.mashmate.ui.theme.MashColors
import org.kszm.mashmate.ui.theme.Metric

/**
 * One barrel: its details, the latest values, and its samples, newest first. Edit and Delete are in the ⋮ menu;
 * a sample opens in a sheet for editing. The chart shows one metric over time.
 */
@Composable
fun BarrelScreen(
    barrelId: String,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    viewModel: BarrelViewModel = koinViewModel { parametersOf(barrelId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sampleForm by viewModel.samples.form.collectAsStateWithLifecycle()
    LaunchedEffect(state.gone) {
        if (state.gone) onBack()
    }
    val barrel = state.barrel ?: return
    val timeZone = rememberTimeZone()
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

        state.summary.lastSampleAt?.let { last ->
            SectionLabel("Latest · ${Formats.dateTime(last, timeZone)}", Modifier.padding(start = 4.dp, top = 12.dp))
            LatestTiles(state.summary)
            BarrelChart(state.samples.asReversed(), timeZone, Modifier.padding(top = 6.dp))
        }

        Button(
            onClick = viewModel.samples::startNew,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp).heightIn(min = 60.dp),
            shape = RoundedCornerShape(20.dp),
        ) {
            Icon(LucideIcons.Plus, contentDescription = null, Modifier.size(22.dp))
            Text("Add sample", Modifier.padding(start = 10.dp), style = MaterialTheme.typography.bodyLarge)
        }

        SectionLabel("Samples · ${state.summary.sampleCount}", Modifier.padding(start = 4.dp, top = 12.dp))
        if (state.samples.isEmpty()) {
            MashCard(Modifier.fillMaxWidth()) {
                Text(
                    "No samples yet. Add the first one with Add sample.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            SampleList(state.samples.map { it.sample }, timeZone, onOpen = viewModel.samples::startEdit)
        }
    }

    sampleForm?.let { form ->
        SampleSheet(form, barrel.name, state.samples.map { it.sample }, timeZone, viewModel.samples)
    }
    if (confirmDelete) {
        ConfirmDeleteDialog(
            subject = barrel.name,
            message = deleteMessage(state.summary.sampleCount),
            onConfirm = {
                confirmDelete = false
                viewModel.delete()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

/** The 2×2 tiles with the newest known values; the ABV tile explains the estimate when tapped. */
@Composable
private fun LatestTiles(summary: BarrelSummary) {
    var showAbvInfo by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricTile(Metric.TEMPERATURE, "Temperature", summary.temperatureC?.let { "${Formats.temperature(it)} °C" }, Modifier.weight(1f), large = true)
            MetricTile(Metric.PH, "pH", summary.ph?.let(Formats::ph), Modifier.weight(1f), large = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricTile(Metric.BRIX, "Sugar", summary.brix?.let { "${Formats.brix(it)} °Bx" }, Modifier.weight(1f), large = true)
            MetricTile(
                Metric.ABV,
                "ABV est.",
                summary.abv?.let(Formats::abv),
                Modifier.weight(1f),
                large = true,
                footnote = summary.originalBrix?.let { "from ${Formats.brix(it)} °Bx start" },
                onInfo = { showAbvInfo = true },
            )
        }
    }
    if (showAbvInfo) AbvInfoDialog(onDismiss = { showAbvInfo = false })
}

/** The samples in one card, newest first: time, the measured values as tinted pills, and the note. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SampleList(samples: List<Sample>, timeZone: TimeZone, onOpen: (Sample) -> Unit) {
    MashCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 18.dp, vertical = 2.dp)) {
        samples.forEachIndexed { index, sample ->
            if (index > 0) HorizontalDivider(color = MashColors.Divider)
            Column(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = "Edit sample") { onOpen(sample) }
                    .padding(vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        Formats.dateTime(sample.takenAt, timeZone),
                        Modifier.weight(1f).padding(end = 4.dp),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                    sample.temperatureC?.let { ValuePill("${Formats.temperature(it)} °C", Metric.TEMPERATURE) }
                    sample.ph?.let { ValuePill("pH ${Formats.ph(it)}", Metric.PH) }
                    sample.brix?.let { ValuePill("${Formats.brix(it)} °Bx", Metric.BRIX) }
                }
                sample.note?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ValuePill(text: String, metric: Metric) {
    Surface(shape = CircleShape, color = metric.tint) {
        Text(text, Modifier.padding(horizontal = 8.dp, vertical = 3.dp), style = MaterialTheme.typography.bodySmall)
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
