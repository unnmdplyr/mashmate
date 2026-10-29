package org.kszm.mashmate.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.kszm.mashmate.ui.components.MashCard
import org.kszm.mashmate.ui.components.MetricTile
import org.kszm.mashmate.ui.components.PillChip
import org.kszm.mashmate.ui.components.SectionLabel

/** Every theme building block on one screen, with example data from the mockup, to compare against it. */
@Composable
fun ThemeGallery(modifier: Modifier = Modifier) {
    var year by remember { mutableIntStateOf(2026) }
    Column(
        modifier
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column {
            SectionLabel("Mash log")
            Text("MashMate", style = MaterialTheme.typography.displaySmall)
        }

        SectionLabel("Season")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (y in listOf(2026, 2025, 2024)) {
                PillChip(y.toString(), selected = y == year, onClick = { year = y })
            }
        }

        SectionLabel("Barrels · 1")
        MashCard(onClick = {}) {
            Text("Plum 1", style = MaterialTheme.typography.titleLarge)
            SectionLabel("Plum · 200 L", Modifier.padding(top = 4.dp, bottom = 12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MetricTile(Metric.TEMPERATURE, "°C", "17.2", Modifier.weight(1f))
                MetricTile(Metric.PH, "pH", "3.36", Modifier.weight(1f))
                MetricTile(Metric.BRIX, "°Bx", "4.9", Modifier.weight(1f))
                MetricTile(Metric.ABV, "ABV", "7.6%", Modifier.weight(1f))
            }
            Text(
                "Last sample · Oct 18, 08:40",
                Modifier.padding(top = 12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SectionLabel("Latest · Oct 18, 08:40")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricTile(Metric.TEMPERATURE, "Temperature", "17.2 °C", Modifier.weight(1f), large = true)
            MetricTile(Metric.PH, "pH", "3.36", Modifier.weight(1f), large = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricTile(Metric.BRIX, "Sugar", "4.9 °Bx", Modifier.weight(1f), large = true)
            MetricTile(Metric.ABV, "ABV est.", "7.6 %", Modifier.weight(1f), large = true, footnote = "from 18.2 °Bx start")
        }

        Button(onClick = {}, Modifier.fillMaxWidth()) { Text("Add sample") }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilledTonalButton(onClick = {}, Modifier.weight(1f)) { Text("Cancel") }
            Button(onClick = {}, Modifier.weight(1f)) { Text("Save") }
        }

        Text(
            "Body text in IBM Plex Mono: Bistrica plums, destoned, EC-1118 yeast.",
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Preview
@Composable
private fun ThemeGalleryPreview() {
    MashMateTheme { ThemeGallery() }
}
