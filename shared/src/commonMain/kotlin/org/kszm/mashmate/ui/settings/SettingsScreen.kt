package org.kszm.mashmate.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.kszm.mashmate.ui.components.InfoBanner
import org.kszm.mashmate.ui.components.MashCard
import org.kszm.mashmate.ui.components.SectionLabel
import org.kszm.mashmate.ui.icons.LucideIcons
import org.kszm.mashmate.ui.theme.MashColors

/** Export and import of all data, and About with the version and the open-source licenses. */
@Composable
fun SettingsScreen(
    contentPadding: PaddingValues,
    onOpenLicenses: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
    appInfo: AppInfo = koinInject(),
) {
    val status by viewModel.status.collectAsStateWithLifecycle()
    val pickers = rememberTransferPickers(
        onCsvFolder = viewModel::exportCsv,
        onXlsxTarget = viewModel::exportXlsx,
        onCsvFiles = viewModel::importCsv,
        onXlsxFile = viewModel::importXlsx,
    )
    val enabled = !status.busy

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(contentPadding)
                .padding(horizontal = 16.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Settings", Modifier.padding(start = 4.dp, end = 4.dp, bottom = 12.dp), style = MaterialTheme.typography.displaySmall)

            SectionLabel("Export", Modifier.padding(horizontal = 4.dp))
            RowsCard {
                ActionRow(LucideIcons.Download, "CSV files", "Three files into a folder you pick", enabled, pickers.exportCsv)
                RowDivider()
                ActionRow(LucideIcons.FileSpreadsheet, "XLSX workbook", "Sheets: Years, Barrels, Samples", enabled) {
                    pickers.exportXlsx(viewModel.exportName())
                }
            }

            SectionLabel("Import", Modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp))
            RowsCard {
                ActionRow(LucideIcons.Upload, "CSV files", "Select all three files at once", enabled, pickers.importCsv)
                RowDivider()
                ActionRow(LucideIcons.FileSpreadsheet, "XLSX workbook", "One file, three sheets", enabled, pickers.importXlsx)
            }
            InfoBanner("Import merges", "Imported data is merged with the data already on this phone.", Modifier.fillMaxWidth())

            SectionLabel("About", Modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp))
            RowsCard {
                ValueRow("Version", appInfo.versionName)
                RowDivider()
                ValueRow("ABV estimate", "Terrill formula")
                RowDivider()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clickable(role = Role.Button, onClick = onOpenLicenses)
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Open-source licenses", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Icon(LucideIcons.ChevronRight, contentDescription = null, Modifier.size(20.dp))
                }
            }
        }

        val exported = status as? TransferStatus.Exported
        if (exported != null) {
            ExportedBar(
                exported,
                onDismiss = viewModel::dismiss,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(contentPadding)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }

    TransferDialogs(status, onDismiss = viewModel::dismiss)
}

/** A white card whose rows reach its edges, so a tapped row's ripple fills the card's width. */
@Composable
private fun RowsCard(content: @Composable () -> Unit) {
    MashCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 2.dp)) { content() }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = MashColors.Divider)
}

/** An icon, a title with a subtitle under it, and a chevron; the whole row is the button. */
@Composable
private fun ActionRow(icon: ImageVector, title: String, subtitle: String, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, contentDescription = null, Modifier.size(24.dp), tint = MashColors.InkMuted)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(LucideIcons.ChevronRight, contentDescription = null, Modifier.size(20.dp))
    }
}

@Composable
private fun ValueRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
