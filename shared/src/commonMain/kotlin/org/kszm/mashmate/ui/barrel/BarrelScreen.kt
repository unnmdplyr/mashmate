package org.kszm.mashmate.ui.barrel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material3.IconButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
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
import org.kszm.mashmate.ui.components.ClosedInfoDialog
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
 * One barrel: its details, the latest values, and its samples, newest first. Edit, Close and Delete are in the
 * ⋮ menu; a sample opens in a sheet for editing. The chart shows one metric over time. A closed barrel is read only:
 * a banner says so, its tiles are grey, there is no Add sample, its samples do not open, and the menu offers Reopen.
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
    val closed = barrel.closed
    val timeZone = rememberTimeZone()
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var confirmClose by rememberSaveable { mutableStateOf(false) }
    var confirmReopen by rememberSaveable { mutableStateOf(false) }
    var showClosedInfo by rememberSaveable { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(if (closed) MashColors.ClosedPage else MaterialTheme.colorScheme.background)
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
            BarrelMenu(
                closed,
                onEdit = onEdit,
                onClose = { confirmClose = true },
                onReopen = { confirmReopen = true },
                onDelete = { confirmDelete = true },
            )
        }
        if (closed) ClosedBanner(barrel, timeZone, onInfo = { showClosedInfo = true }, Modifier.padding(top = 8.dp))
        BarrelDetails(barrel, Modifier.padding(horizontal = 4.dp, vertical = 8.dp))

        state.summary.lastSampleAt?.let { last ->
            SectionLabel("${if (closed) "Final" else "Latest"} · ${Formats.dateTime(last, timeZone)}", Modifier.padding(start = 4.dp, top = 12.dp))
            LatestTiles(state.summary, muted = closed)
            BarrelChart(state.samples.asReversed(), timeZone, Modifier.padding(top = 6.dp), muted = closed)
        }

        if (!closed) {
            Button(
                onClick = viewModel.samples::startNew,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp).heightIn(min = 60.dp),
                shape = RoundedCornerShape(20.dp),
            ) {
                Icon(LucideIcons.Plus, contentDescription = null, Modifier.size(22.dp))
                Text("Add sample", Modifier.padding(start = 10.dp), style = MaterialTheme.typography.bodyLarge)
            }
        }

        SectionLabel(
            "Samples · ${state.summary.sampleCount}${if (closed) " · read only" else ""}",
            Modifier.padding(start = 4.dp, top = 12.dp),
        )
        if (state.samples.isEmpty()) {
            MashCard(
                Modifier.fillMaxWidth(),
                color = if (closed) MashColors.ClosedSurface else MaterialTheme.colorScheme.surface,
                outline = if (closed) MashColors.ClosedOutline else MaterialTheme.colorScheme.outline,
            ) {
                Text(
                    if (closed) "No samples." else "No samples yet. Add the first one with Add sample.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            SampleList(
                state.samples.map { it.sample },
                timeZone,
                onOpen = if (closed) null else viewModel.samples::startEdit,
                muted = closed,
            )
        }
    }

    sampleForm?.let { form ->
        SampleSheet(form, barrel.name, state.samples.map { it.sample }, timeZone, viewModel.samples)
    }
    if (confirmClose) {
        CloseBarrelDialog(
            barrel,
            state.summary,
            remember { viewModel.closingDraft() },
            timeZone,
            onConfirm = { closedAt, note ->
                confirmClose = false
                viewModel.close(closedAt, note)
            },
            onDismiss = { confirmClose = false },
        )
    }
    if (confirmReopen) {
        ReopenBarrelDialog(
            barrel,
            timeZone,
            onConfirm = {
                confirmReopen = false
                viewModel.reopen()
            },
            onDismiss = { confirmReopen = false },
        )
    }
    if (showClosedInfo) ClosedInfoDialog(onDismiss = { showClosedInfo = false })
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

/**
 * "🔒 | CLOSED · OCT 25, 2026 / Distilled / Read only…": the closed barrel's banner, with an ⓘ explaining it.
 */
@Composable
private fun ClosedBanner(barrel: Barrel, timeZone: TimeZone, onInfo: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.semantics(mergeDescendants = false) { liveRegion = LiveRegionMode.Polite }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            Modifier.size(56.dp),
            shape = CircleShape,
            color = MashColors.ClosedBanner,
            contentColor = MashColors.TileLabel,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Box(contentAlignment = Alignment.Center) { Icon(LucideIcons.Lock, contentDescription = null, Modifier.size(28.dp)) }
        }
        Surface(
            Modifier.weight(1f),
            shape = RoundedCornerShape(18.dp),
            color = MashColors.ClosedBanner,
            border = BorderStroke(1.dp, MashColors.ClosedOutline),
        ) {
            Row(Modifier.padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        listOfNotNull("Closed", barrel.closedAt?.let { Formats.date(it, timeZone) }).joinToString(" · ").uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    )
                    barrel.closedNote?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    Text(
                        "Read only. Reopen or delete it from the ⋮ menu.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onInfo) {
                    Icon(LucideIcons.Info, contentDescription = "What does closed mean?", Modifier.size(20.dp), tint = MashColors.InkMuted)
                }
            }
        }
    }
}

/** The 2×2 tiles with the newest known values; the ABV tile explains the estimate when tapped. Greyed when [muted]. */
@Composable
private fun LatestTiles(summary: BarrelSummary, muted: Boolean) {
    var showAbvInfo by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricTile(Metric.TEMPERATURE, "Temperature", summary.temperatureC?.let { "${Formats.temperature(it)} °C" }, Modifier.weight(1f), large = true, muted = muted)
            MetricTile(Metric.PH, "pH", summary.ph?.let(Formats::ph), Modifier.weight(1f), large = true, muted = muted)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricTile(Metric.BRIX, "Sugar", summary.brix?.let { "${Formats.brix(it)} °Bx" }, Modifier.weight(1f), large = true, muted = muted)
            MetricTile(
                Metric.ABV,
                "ABV est.",
                summary.abv?.let(Formats::abv),
                Modifier.weight(1f),
                large = true,
                footnote = summary.originalBrix?.let { "from ${Formats.brix(it)} °Bx start" },
                onInfo = { showAbvInfo = true },
                muted = muted,
            )
        }
    }
    if (showAbvInfo) AbvInfoDialog(onDismiss = { showAbvInfo = false })
}

/**
 * The samples in one card, newest first: time, the measured values as tinted pills, and the note.
 * Without [onOpen] (a closed barrel) the rows do not open; [muted] greys the card and pills.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SampleList(samples: List<Sample>, timeZone: TimeZone, onOpen: ((Sample) -> Unit)?, muted: Boolean) {
    MashCard(
        Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 2.dp),
        color = if (muted) MashColors.ClosedSurface else MaterialTheme.colorScheme.surface,
        outline = if (muted) MashColors.ClosedOutline else MaterialTheme.colorScheme.outline,
    ) {
        samples.forEachIndexed { index, sample ->
            if (index > 0) HorizontalDivider(color = MashColors.Divider)
            Column(
                Modifier
                    .fillMaxWidth()
                    .then(if (onOpen == null) Modifier else Modifier.clickable(onClickLabel = "Edit sample") { onOpen(sample) })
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
                    sample.temperatureC?.let { ValuePill("${Formats.temperature(it)} °C", Metric.TEMPERATURE, muted) }
                    sample.ph?.let { ValuePill("pH ${Formats.ph(it)}", Metric.PH, muted) }
                    sample.brix?.let { ValuePill("${Formats.brix(it)} °Bx", Metric.BRIX, muted) }
                }
                sample.note?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ValuePill(text: String, metric: Metric, muted: Boolean) {
    Surface(shape = CircleShape, color = metric.tint(muted)) {
        Text(text, Modifier.padding(horizontal = 8.dp, vertical = 3.dp), style = MaterialTheme.typography.bodySmall)
    }
}

/** Edit, Close barrel… and Delete; for a closed barrel only Reopen barrel… and Delete. */
@Composable
private fun BarrelMenu(closed: Boolean, onEdit: () -> Unit, onClose: () -> Unit, onReopen: () -> Unit, onDelete: () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    Box {
        CircleIconButton(LucideIcons.EllipsisVertical, "Barrel actions", onClick = { open = true })
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            if (closed) {
                DropdownMenuItem(
                    text = { Text("Reopen barrel…") },
                    onClick = { open = false; onReopen() },
                    leadingIcon = { Icon(LucideIcons.LockOpen, contentDescription = null, Modifier.size(20.dp)) },
                )
            } else {
                DropdownMenuItem(
                    text = { Text("Edit") },
                    onClick = { open = false; onEdit() },
                    leadingIcon = { Icon(LucideIcons.Pencil, contentDescription = null, Modifier.size(20.dp)) },
                )
                DropdownMenuItem(
                    text = { Text("Close barrel…") },
                    onClick = { open = false; onClose() },
                    leadingIcon = { Icon(LucideIcons.Lock, contentDescription = null, Modifier.size(20.dp)) },
                )
            }
            HorizontalDivider(color = MashColors.Divider)
            DropdownMenuItem(
                text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                onClick = { open = false; onDelete() },
                leadingIcon = { Icon(LucideIcons.Trash, contentDescription = null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.error) },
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
            val muted = barrel.closed
            barrel.fruitType?.let { DetailChip(it, Metric.BRIX.tint(muted), muted) }
            barrel.volumeLiters?.let { DetailChip(Formats.liters(it), Metric.PH.tint(muted), muted) }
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
private fun DetailChip(text: String, color: Color, muted: Boolean) {
    Surface(shape = CircleShape, color = color, border = BorderStroke(1.dp, if (muted) MashColors.ClosedOutline else MaterialTheme.colorScheme.outline)) {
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
