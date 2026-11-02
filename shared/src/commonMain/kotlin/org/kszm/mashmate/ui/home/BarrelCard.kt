package org.kszm.mashmate.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.datetime.TimeZone
import org.kszm.mashmate.ui.components.AbvInfoDialog
import org.kszm.mashmate.ui.components.MashCard
import org.kszm.mashmate.ui.components.MetricTile
import org.kszm.mashmate.ui.components.SectionLabel
import org.kszm.mashmate.ui.format.Formats
import org.kszm.mashmate.ui.icons.LucideIcons
import org.kszm.mashmate.ui.theme.Metric

/** One barrel on the home screen: name, fruit and volume, sample count, the latest values and the last sample's time. */
@Composable
fun BarrelCard(item: BarrelItem, timeZone: TimeZone, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val barrel = item.barrel
    val summary = item.summary
    var showAbvInfo by rememberSaveable { mutableStateOf(false) }

    MashCard(modifier.fillMaxWidth(), onClick = onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(barrel.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val details = listOfNotNull(barrel.fruitType, barrel.volumeLiters?.let(Formats::liters))
                if (details.isNotEmpty()) {
                    SectionLabel(details.joinToString(" · "))
                }
            }
            SampleCountBadge(summary.sampleCount)
        }
        if (summary.sampleCount > 0) {
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MetricTile(Metric.TEMPERATURE, "°C", summary.temperatureC?.let(Formats::temperature), Modifier.weight(1f))
                MetricTile(Metric.PH, "pH", summary.ph?.let(Formats::ph), Modifier.weight(1f))
                MetricTile(Metric.BRIX, "°Bx", summary.brix?.let(Formats::brix), Modifier.weight(1f))
                MetricTile(
                    Metric.ABV,
                    "ABV",
                    summary.abv?.let { "${Formats.fixed(it, 1)}%" },
                    Modifier.weight(1f),
                    onInfo = { showAbvInfo = true },
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val last = summary.lastSampleAt
            Text(
                if (last == null) "No samples yet" else "Last sample · ${Formats.dateTime(last, timeZone)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Icon(LucideIcons.ChevronRight, contentDescription = null, Modifier.size(18.dp))
        }
    }
    if (showAbvInfo) AbvInfoDialog(onDismiss = { showAbvInfo = false })
}

@Composable
private fun SampleCountBadge(count: Int) {
    val description = if (count == 1) "1 sample" else "$count samples"
    Surface(
        Modifier.semantics { contentDescription = description },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
        Box(Modifier.sizeIn(minWidth = 32.dp, minHeight = 32.dp).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
            Text(count.toString(), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
        }
    }
}
