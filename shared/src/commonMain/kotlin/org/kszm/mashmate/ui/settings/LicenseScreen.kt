package org.kszm.mashmate.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.kszm.mashmate.ui.components.MashCard
import org.kszm.mashmate.ui.components.SectionLabel

/** One component's details and the full text of each license it is used under. */
@Composable
fun LicenseScreen(
    id: String,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    viewModel: LicenseViewModel = koinViewModel { parametersOf(id) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val entry = (state as? LicenseState.Loaded)?.entry
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 16.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ScreenHeader(entry?.name ?: "License", entry?.licenseNames.orEmpty(), onBack)
        if (state == LicenseState.Missing) {
            Text("This entry is no longer in the list.", style = MaterialTheme.typography.bodyMedium)
        }
        if (entry == null) return@Column

        val muted = MaterialTheme.colorScheme.onSurfaceVariant
        Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val details = listOf(entry.versions, entry.author).filter { it.isNotBlank() }.joinToString(" · ")
            if (details.isNotEmpty()) Text(details, style = MaterialTheme.typography.bodySmall, color = muted)
            if (entry.description.isNotBlank()) Text(entry.description, style = MaterialTheme.typography.bodySmall)
            entry.website?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = muted) }
        }
        // Fonts and icons are not published modules; their ids are only keys.
        if (entry.kind == LicenseKind.LIBRARY) {
            SectionLabel(if (entry.modules.size == 1) "Module" else "Modules · ${entry.modules.size}", Modifier.padding(start = 4.dp, top = 6.dp))
            MashCard(Modifier.fillMaxWidth()) {
                SelectionContainer {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (module in entry.modules) {
                            Text(
                                listOf(module.id, module.version).filter { it.isNotBlank() }.joinToString("  "),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        }
        SectionLabel(if (entry.licenses.size == 1) "License" else "Licenses", Modifier.padding(start = 4.dp, top = 6.dp))
        for (license in entry.licenses) {
            if (entry.licenses.size > 1) SectionLabel(license.name, Modifier.padding(start = 4.dp, top = 6.dp))
            MashCard(Modifier.fillMaxWidth()) {
                SelectionContainer {
                    Text(
                        license.content.ifBlank { license.url ?: license.name },
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}
