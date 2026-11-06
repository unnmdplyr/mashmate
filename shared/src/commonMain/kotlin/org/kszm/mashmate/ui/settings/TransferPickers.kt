package org.kszm.mashmate.ui.settings

import androidx.compose.runtime.Composable

/**
 * Opens the system's pickers for choosing where to export or what to import. Each picker reports the chosen
 * location as text (a content URI on Android); nothing is reported when the user backs out.
 */
class TransferPickers(
    /** Pick a folder; the CSV files go into a new folder inside it. */
    val exportCsv: () -> Unit,
    /** Create a file, offering [suggestedName] (without extension) as its name. */
    val exportXlsx: (suggestedName: String) -> Unit,
    /** Pick several files: the three CSV files. */
    val importCsv: () -> Unit,
    val importXlsx: () -> Unit,
)

@Composable
expect fun rememberTransferPickers(
    onCsvFolder: (String) -> Unit,
    onXlsxTarget: (String) -> Unit,
    onCsvFiles: (List<String>) -> Unit,
    onXlsxFile: (String) -> Unit,
): TransferPickers
