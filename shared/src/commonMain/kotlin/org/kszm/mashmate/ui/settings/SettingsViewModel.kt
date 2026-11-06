package org.kszm.mashmate.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.kszm.mashmate.domain.FileAccessException
import org.kszm.mashmate.domain.ImportException
import org.kszm.mashmate.transfer.DataTransfer
import org.kszm.mashmate.transfer.ExportResult
import org.kszm.mashmate.transfer.ImportResult
import kotlin.time.Clock

enum class TransferFormat { CSV, XLSX }

/** Where an export or import stands; the Settings screen shows it as a progress dialog, a result or an error. */
sealed interface TransferStatus {
    data object Idle : TransferStatus
    data class Exporting(val format: TransferFormat) : TransferStatus
    data class Importing(val format: TransferFormat) : TransferStatus
    data class Exported(val format: TransferFormat, val result: ExportResult) : TransferStatus
    data class Imported(val format: TransferFormat, val result: ImportResult) : TransferStatus
    /** The import found a problem in the files; nothing was imported. */
    data class ImportFailed(val error: ImportException) : TransferStatus
    /** A picked file could not be read ([writing] false) or written. */
    data class FileFailed(val writing: Boolean) : TransferStatus
}

/**
 * Export and import for the Settings screen. The screen lets the user pick where to write or what to read, then
 * hands the picked location here. One transfer runs at a time; the result stays until [dismiss].
 */
class SettingsViewModel(
    private val transfer: DataTransfer,
    private val clock: Clock,
    private val timeZone: TimeZone,
) : ViewModel() {
    private val _status = MutableStateFlow<TransferStatus>(TransferStatus.Idle)
    val status: StateFlow<TransferStatus> = _status.asStateFlow()

    /** "mashmate-2026-11-06": today's date, the name offered for an exported file or folder. */
    fun exportName(): String = "mashmate-${clock.now().toLocalDateTime(timeZone).date}"

    fun exportCsv(parent: String) = run(TransferStatus.Exporting(TransferFormat.CSV)) {
        TransferStatus.Exported(TransferFormat.CSV, transfer.exportCsv(parent, exportName()))
    }

    fun exportXlsx(file: String) = run(TransferStatus.Exporting(TransferFormat.XLSX)) {
        TransferStatus.Exported(TransferFormat.XLSX, transfer.exportXlsx(file))
    }

    fun importCsv(files: List<String>) = run(TransferStatus.Importing(TransferFormat.CSV)) {
        TransferStatus.Imported(TransferFormat.CSV, transfer.importCsv(files))
    }

    fun importXlsx(file: String) = run(TransferStatus.Importing(TransferFormat.XLSX)) {
        TransferStatus.Imported(TransferFormat.XLSX, transfer.importXlsx(file))
    }

    /** Closes the result or error. */
    fun dismiss() {
        if (!_status.value.busy) _status.value = TransferStatus.Idle
    }

    private fun run(working: TransferStatus, block: suspend () -> TransferStatus) {
        if (_status.value.busy) return
        _status.value = working
        viewModelScope.launch {
            _status.value = try {
                block()
            } catch (e: ImportException) {
                TransferStatus.ImportFailed(e)
            } catch (e: FileAccessException) {
                TransferStatus.FileFailed(e.writing)
            }
        }
    }
}

/** An export or import is running. */
val TransferStatus.busy: Boolean get() = this is TransferStatus.Exporting || this is TransferStatus.Importing
