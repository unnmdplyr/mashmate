package org.kszm.mashmate.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.kszm.mashmate.ui.components.CircleIconButton
import org.kszm.mashmate.ui.components.MashCard
import org.kszm.mashmate.ui.components.SectionLabel
import org.kszm.mashmate.ui.icons.LucideIcons
import org.kszm.mashmate.ui.theme.MashColors

/** Every third-party component of the app with its license; tapping one shows the license text. */
@Composable
fun LicensesScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onOpen: (id: String) -> Unit,
    viewModel: LicensesViewModel = koinViewModel(),
    appInfo: AppInfo = koinInject(),
) {
    val sections by viewModel.sections.collectAsStateWithLifecycle()
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 16.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ScreenHeader("Open-source licenses", "MashMate ${appInfo.versionName}", onBack)
        Text(
            "MashMate is built with these libraries, fonts and icons. Tap one to read its license.",
            Modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp, bottom = 6.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val loaded = sections ?: return@Column
        if (loaded.assets.isNotEmpty()) {
            SectionLabel("Fonts & icons", Modifier.padding(horizontal = 4.dp))
            EntriesCard(loaded.assets, onOpen)
        }
        SectionLabel("Libraries · ${loaded.libraries.size}", Modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp))
        EntriesCard(loaded.libraries, onOpen)
    }
}

/** A round back button and a title with a small upper-case line under it. */
@Composable
internal fun ScreenHeader(title: String, subtitle: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        CircleIconButton(LucideIcons.ArrowLeft, "Back", onClick = onBack)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.headlineSmall)
            SectionLabel(subtitle)
        }
    }
}

@Composable
private fun EntriesCard(entries: List<LicenseEntry>, onOpen: (String) -> Unit) {
    MashCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 2.dp)) {
        entries.forEachIndexed { i, entry ->
            if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = MashColors.Divider)
            EntryRow(entry, onClick = { onOpen(entry.id) })
        }
    }
}

/** The name with version and author under it, the license as a small chip, and a chevron. */
@Composable
private fun EntryRow(entry: LicenseEntry, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(entry.name, style = MaterialTheme.typography.bodyMedium)
            val details = entry.details()
            if (details.isNotEmpty()) {
                Text(
                    details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (entry.licenses.isNotEmpty()) LicenseChip(entry.licenseIds)
        Icon(LucideIcons.ChevronRight, contentDescription = null, Modifier.size(18.dp))
    }
}

/**
 * "4.2.2 · 5 modules · Kotzilla": versions, how many modules a merged entry has, and the author last, as the part
 * cut off when the line is too long.
 */
internal fun LicenseEntry.details(): String =
    listOf(versions, if (modules.size > 1) "${modules.size} modules" else "", author).filter { it.isNotBlank() }.joinToString(" · ")

@Composable
private fun LicenseChip(text: String) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.background, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
        Text(text, Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}
