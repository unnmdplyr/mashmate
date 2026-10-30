package org.kszm.mashmate.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.datetime.TimeZone
import org.kszm.mashmate.domain.Barrel
import org.kszm.mashmate.ui.components.MashCard
import org.kszm.mashmate.ui.components.SectionLabel
import org.kszm.mashmate.ui.format.Formats
import org.kszm.mashmate.ui.icons.LucideIcons

/** One barrel on the home screen. Step 18 adds its latest sample values, as tiles, and the sample count. */
@Composable
fun BarrelCard(barrel: Barrel, timeZone: TimeZone, onClick: () -> Unit, modifier: Modifier = Modifier) {
    MashCard(modifier.fillMaxWidth(), onClick = onClick) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(barrel.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val details = listOfNotNull(barrel.fruitType, barrel.volumeLiters?.let(Formats::liters))
            if (details.isNotEmpty()) {
                SectionLabel(details.joinToString(" · "))
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Added · ${Formats.date(barrel.addedAt, timeZone)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Icon(LucideIcons.ChevronRight, contentDescription = null, Modifier.size(18.dp))
        }
    }
}
