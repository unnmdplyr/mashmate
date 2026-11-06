package org.kszm.mashmate.ui.settings

import android.content.ActivityNotFoundException
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import org.kszm.mashmate.transfer.AndroidDataTransfer

/** The storage access framework's pickers; the app needs no storage permission, only what the user picks. */
@Composable
actual fun rememberTransferPickers(
    onCsvFolder: (String) -> Unit,
    onXlsxTarget: (String) -> Unit,
    onCsvFiles: (List<String>) -> Unit,
    onXlsxFile: (String) -> Unit,
): TransferPickers {
    val csvFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let { onCsvFolder(it.toString()) }
    }
    val xlsxTarget = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(AndroidDataTransfer.XLSX_TYPE)) { uri ->
        uri?.let { onXlsxTarget(it.toString()) }
    }
    val csvFiles = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) onCsvFiles(uris.map { it.toString() })
    }
    val xlsxFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { onXlsxFile(it.toString()) }
    }
    return remember(csvFolder, xlsxTarget, csvFiles, xlsxFile) {
        TransferPickers(
            exportCsv = { csvFolder.open(null) },
            exportXlsx = { name -> xlsxTarget.open("$name.xlsx") },
            importCsv = { csvFiles.open(AndroidDataTransfer.CSV_TYPES) },
            importXlsx = { xlsxFile.open(arrayOf(AndroidDataTransfer.XLSX_TYPE)) },
        )
    }
}

/** Opens the picker; a phone without a files app has none, and then nothing happens. */
private fun <I> ManagedActivityResultLauncher<I, *>.open(input: I) {
    try {
        launch(input)
    } catch (_: ActivityNotFoundException) {
    }
}
