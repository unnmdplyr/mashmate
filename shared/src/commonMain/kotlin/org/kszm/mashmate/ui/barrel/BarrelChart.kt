package org.kszm.mashmate.ui.barrel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kotlinx.datetime.TimeZone
import org.kszm.mashmate.service.SampleWithAbv
import org.kszm.mashmate.ui.components.AbvInfoDialog
import org.kszm.mashmate.ui.components.MashCard
import org.kszm.mashmate.ui.format.Formats
import org.kszm.mashmate.ui.icons.LucideIcons
import org.kszm.mashmate.ui.theme.MashColors
import kotlin.math.roundToInt

private val ChartHeight = 160.dp
private val YLabelWidth = 36.dp

/**
 * The barrel's readings over time for one metric at a time, picked with the toggle above the chart:
 * a line with a light area under it and a dot per reading. The ABV chart is marked as an estimate.
 * [samples] oldest first. [muted] draws it in darker, greyed colours, for a closed barrel.
 */
@Composable
fun BarrelChart(samples: List<SampleWithAbv>, timeZone: TimeZone, modifier: Modifier = Modifier, muted: Boolean = false) {
    var metric by rememberSaveable { mutableStateOf(ChartMetric.BRIX) }
    var showAbvInfo by rememberSaveable { mutableStateOf(false) }
    val model = ChartModel.of(samples, metric)
    val color = metric.metric.chart(muted)
    val cardColor = if (muted) MashColors.ClosedSurface else MaterialTheme.colorScheme.surface

    MashCard(
        modifier.fillMaxWidth(),
        color = cardColor,
        outline = if (muted) MashColors.ClosedOutline else MaterialTheme.colorScheme.outline,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            MetricToggle(metric, onSelect = { metric = it }, selectedColor = if (muted) MashColors.ClosedSelected else MaterialTheme.colorScheme.primary)
            // As tall as the ABV info button's touch target, so the chart does not jump when switching to or from ABV.
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(metric.title, style = MaterialTheme.typography.titleMedium)
                if (metric == ChartMetric.ABV) {
                    Surface(onClick = { showAbvInfo = true }, shape = CircleShape, color = Color.Transparent) {
                        Icon(
                            LucideIcons.Info,
                            contentDescription = "About the ABV estimate",
                            Modifier.padding(6.dp).size(18.dp),
                            tint = MashColors.TileLabel,
                        )
                    }
                }
                Row(
                    Modifier.weight(1f),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(10.dp).background(color, CircleShape))
                    Text(
                        metric.unit,
                        Modifier.padding(start = 6.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (model.points.isEmpty()) {
                Text(
                    "No ${metric.label} readings yet.",
                    Modifier.padding(vertical = 24.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                ChartArea(model, color, dotFill = cardColor, timeZone)
            }
        }
    }
    if (showAbvInfo) AbvInfoDialog(onDismiss = { showAbvInfo = false })
}

/** The segmented control: a muted track with one pill per metric, the selected one in [selectedColor]. */
@Composable
private fun MetricToggle(selected: ChartMetric, onSelect: (ChartMetric) -> Unit, selectedColor: Color) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = CircleShape, color = colors.surfaceVariant, border = BorderStroke(1.dp, colors.outline)) {
        Row(Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (metric in ChartMetric.entries) {
                val isSelected = metric == selected
                Surface(
                    onClick = { onSelect(metric) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .semantics {
                            role = Role.Tab
                            this.selected = isSelected
                        },
                    shape = CircleShape,
                    color = if (isSelected) selectedColor else Color.Transparent,
                    contentColor = if (isSelected) colors.onPrimary else colors.onSurface,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            metric.label.uppercase(),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = MaterialTheme.typography.labelSmall.letterSpacing),
                        )
                    }
                }
            }
        }
    }
}

/** Tick labels on the left, the drawing, and the dates under it. */
@Composable
private fun ChartArea(model: ChartModel, color: Color, dotFill: Color, timeZone: TimeZone) {
    val grid = MashColors.ChartGrid
    val axis = MaterialTheme.colorScheme.outline
    val last = model.points.last()
    val description = "${model.metric.title}: ${model.points.size} readings, " +
        "latest ${Formats.fixed(last.value, model.metric.valueDecimals)} ${model.metric.unit} on ${Formats.dateTime(last.takenAt, timeZone)}"

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AxisLabels(
                model.yTicks.map { model.yFraction(it) to Formats.fixed(it, model.metric.tickDecimals) },
                vertical = true,
                modifier = Modifier.width(YLabelWidth).height(ChartHeight),
            )
            Canvas(
                Modifier
                    .weight(1f)
                    .height(ChartHeight)
                    .semantics { contentDescription = description },
            ) {
                val w = size.width
                val h = size.height
                fun at(point: ChartPoint) = Offset(point.x * w, h - model.yFraction(point.value) * h)

                for (tick in model.yTicks) {
                    val y = h - model.yFraction(tick) * h
                    drawLine(grid, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
                }
                drawLine(axis, Offset(0f, 0f), Offset(0f, h), strokeWidth = 1.dp.toPx())
                drawLine(axis, Offset(0f, h), Offset(w, h), strokeWidth = 1.dp.toPx())

                val offsets = model.points.map(::at)
                if (offsets.size > 1) {
                    val line = Path().apply {
                        moveTo(offsets.first().x, offsets.first().y)
                        offsets.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    val area = Path().apply {
                        addPath(line)
                        lineTo(offsets.last().x, h)
                        lineTo(offsets.first().x, h)
                        close()
                    }
                    drawPath(area, color.copy(alpha = 0.13f))
                    drawPath(line, color, style = Stroke(2.25.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                for (offset in offsets) {
                    drawCircle(dotFill, radius = 3.5.dp.toPx(), center = offset)
                    drawCircle(color, radius = 3.5.dp.toPx(), center = offset, style = Stroke(2.dp.toPx()))
                }
            }
        }
        // Evenly spaced in time; a date already shown by the previous label is left out (a short span repeats days).
        val dates = model.xLabels.mapIndexed { i, instant ->
            val x = if (model.xLabels.size == 1) 0.5f else i.toFloat() / (model.xLabels.size - 1)
            x to Formats.shortDate(instant, timeZone)
        }
        AxisLabels(
            dates.filterIndexed { i, (_, text) -> i == 0 || text != dates[i - 1].second },
            vertical = false,
            modifier = Modifier.fillMaxWidth().padding(start = YLabelWidth + 6.dp),
        )
    }
}

/**
 * Axis labels each centred on its position: [labels] are (fraction along the axis, text). Vertical labels are
 * right-aligned beside the chart, 0 at the bottom; horizontal ones run under it, kept inside its width.
 */
@Composable
private fun AxisLabels(labels: List<Pair<Float, String>>, vertical: Boolean, modifier: Modifier = Modifier) {
    val style = MaterialTheme.typography.labelSmall
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Layout(
        content = { labels.forEach { (_, text) -> Text(text, style = style, color = color, maxLines = 1) } },
        modifier = modifier,
    ) { measurables, constraints ->
        val placeables = measurables.map { it.measure(Constraints()) }
        val width = constraints.maxWidth
        val height = if (vertical) constraints.maxHeight else placeables.maxOfOrNull { it.height } ?: 0
        layout(width, height) {
            placeables.forEachIndexed { i, placeable ->
                val fraction = labels[i].first
                if (vertical) {
                    placeable.place(width - placeable.width, ((1 - fraction) * height - placeable.height / 2f).roundToInt())
                } else {
                    val x = (fraction * width - placeable.width / 2f).roundToInt().coerceIn(0, maxOf(0, width - placeable.width))
                    placeable.place(x, 0)
                }
            }
        }
    }
}
