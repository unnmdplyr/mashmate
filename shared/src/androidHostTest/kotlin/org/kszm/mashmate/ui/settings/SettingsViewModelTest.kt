package org.kszm.mashmate.ui.settings

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import org.kszm.mashmate.domain.FileAccessException
import org.kszm.mashmate.domain.ImportException
import org.kszm.mashmate.domain.ImportProblem
import org.kszm.mashmate.service.TestClock
import org.kszm.mashmate.transfer.DataTransfer
import org.kszm.mashmate.transfer.ExportResult
import org.kszm.mashmate.transfer.ExportSummary
import org.kszm.mashmate.transfer.ImportCounts
import org.kszm.mashmate.transfer.ImportResult
import org.kszm.mashmate.transfer.ImportSummary
import org.kszm.mashmate.ui.ViewModelScope
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class SettingsViewModelTest {

    private val scope = ViewModelScope()
    private val transfer = FakeTransfer()
    // 23:30 UTC is already the next day in Budapest.
    private val clock = TestClock(Instant.parse("2026-11-05T23:30:00Z"))
    private val viewModel = scope.track(SettingsViewModel(transfer, clock, TimeZone.of("Europe/Budapest")))

    @AfterTest
    fun tearDown() = scope.close()

    @Test
    fun exportsAreNamedAfterTodayInThePhonesTimeZone() {
        assertEquals("mashmate-2026-11-06", viewModel.exportName())
    }

    @Test
    fun aCsvExportGoesIntoAFolderNamedAfterTodayAndReportsWhatItWrote() = runTest {
        viewModel.exportCsv("content://tree")

        val status = viewModel.status.first { it is TransferStatus.Exported }

        assertEquals("content://tree" to "mashmate-2026-11-06", transfer.csvExportedTo)
        assertEquals(TransferStatus.Exported(TransferFormat.CSV, FakeTransfer.EXPORTED), status)
    }

    @Test
    fun anImportShowsProgressUntilItEndsThenItsResultUntilDismissed() = runTest {
        val result = CompletableDeferred<ImportResult>()
        transfer.importResult = result

        viewModel.importXlsx("content://file")
        assertEquals(TransferStatus.Importing(TransferFormat.XLSX), viewModel.status.value)

        result.complete(FakeTransfer.IMPORTED)
        assertEquals(TransferStatus.Imported(TransferFormat.XLSX, FakeTransfer.IMPORTED), viewModel.status.first { !it.busy })

        viewModel.dismiss()
        assertEquals(TransferStatus.Idle, viewModel.status.value)
    }

    @Test
    fun aSecondTransferIsIgnoredWhileOneRuns() = runTest {
        transfer.importResult = CompletableDeferred()
        viewModel.importCsv(listOf("content://a"))

        viewModel.exportXlsx("content://b")
        viewModel.dismiss()

        assertEquals(TransferStatus.Importing(TransferFormat.CSV), viewModel.status.value)
        assertEquals(null, transfer.xlsxExportedTo)
    }

    @Test
    fun aProblemInTheFileIsShownWithItsDetails() = runTest {
        val error = ImportException("samples.csv", 7, ImportProblem.MissingColumn("ph"))
        transfer.importFailure = error

        viewModel.importCsv(listOf("content://a"))

        assertEquals(TransferStatus.ImportFailed(error), viewModel.status.first { !it.busy })
    }

    @Test
    fun aFileThatCannotBeWrittenIsReported() = runTest {
        transfer.exportFailure = FileAccessException(writing = true)

        viewModel.exportXlsx("content://b")

        assertEquals(TransferStatus.FileFailed(writing = true), viewModel.status.first { !it.busy })
    }

    private class FakeTransfer : DataTransfer {
        var csvExportedTo: Pair<String, String>? = null
        var xlsxExportedTo: String? = null
        var importResult = CompletableDeferred(IMPORTED)
        var importFailure: Exception? = null
        var exportFailure: Exception? = null

        override suspend fun exportCsv(parent: String, folderName: String): ExportResult {
            exportFailure?.let { throw it }
            csvExportedTo = parent to folderName
            return EXPORTED
        }

        override suspend fun exportXlsx(file: String): ExportResult {
            exportFailure?.let { throw it }
            xlsxExportedTo = file
            return EXPORTED
        }

        override suspend fun importCsv(files: List<String>) = import()

        override suspend fun importXlsx(file: String) = import()

        private suspend fun import(): ImportResult {
            importFailure?.let { throw it }
            return importResult.await()
        }

        companion object {
            val EXPORTED = ExportResult("mashmate-2026-11-06", ExportSummary(1, 2, 3))
            val IMPORTED = ImportResult("data.xlsx", ImportSummary(ImportCounts(1, 0, 0), ImportCounts(2, 0, 0), ImportCounts(3, 0, 0)))
        }
    }
}
