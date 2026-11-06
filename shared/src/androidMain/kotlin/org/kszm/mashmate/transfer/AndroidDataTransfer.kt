package org.kszm.mashmate.transfer

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.kszm.mashmate.domain.FileAccessException
import java.io.FileNotFoundException
import java.io.IOException

/**
 * Export and import through the storage access framework: the locations are content URIs from the system's
 * pickers, so the app reads and writes only what the user picked, with no storage permission.
 */
class AndroidDataTransfer(
    private val context: Context,
    private val csvExporter: CsvExporter,
    private val csvImporter: CsvImporter,
    private val xlsxExporter: XlsxExporter,
    private val xlsxImporter: XlsxImporter,
) : DataTransfer {
    private val resolver get() = context.contentResolver

    /**
     * The files go into a new folder rather than straight into [parent]: a file name already taken there would
     * make the storage add " (1)", and the import finds the files by their exact names.
     */
    override suspend fun exportCsv(parent: String, folderName: String): ExportResult {
        val export = csvExporter.export()
        return access(writing = true) {
            val tree = parent.toUri()
            val parentDocument = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
            val folder = DocumentsContract.createDocument(resolver, parentDocument, DocumentsContract.Document.MIME_TYPE_DIR, folderName)
                ?: throw IOException("Folder not created")
            for ((name, text) in export.files.files()) {
                val file = DocumentsContract.createDocument(resolver, folder, CSV_TYPE, name) ?: throw IOException("$name not created")
                output(file).use { it.write(text.encodeToByteArray()) }
            }
            ExportResult(displayName(folder) ?: folderName, export.summary)
        }
    }

    override suspend fun exportXlsx(file: String): ExportResult {
        val uri = file.toUri()
        val out = access(writing = true) { output(uri) }
        val summary = out.use { stream -> access(writing = true) { xlsxExporter.export(stream) } }
        return ExportResult(access(writing = true) { displayName(uri) } ?: file, summary)
    }

    override suspend fun importCsv(files: List<String>): ImportResult {
        val named = access(writing = false) {
            files.map { it.toUri() }.associate { uri ->
                (displayName(uri) ?: uri.lastPathSegment.orEmpty()) to input(uri).use { it.readBytes().decodeToString() }
            }
        }
        return ImportResult(null, csvImporter.import(CsvFiles.of(named)))
    }

    override suspend fun importXlsx(file: String): ImportResult {
        val uri = file.toUri()
        val name = access(writing = false) { displayName(uri) }
        val input = access(writing = false) { input(uri) }
        // A file that opens but cannot be read as a workbook is reported by the importer as a malformed file.
        return input.use { ImportResult(name, xlsxImporter.import(it)) }
    }

    private fun output(uri: Uri) = resolver.openOutputStream(uri, "w") ?: throw FileNotFoundException(uri.toString())

    private fun input(uri: Uri) = resolver.openInputStream(uri) ?: throw FileNotFoundException(uri.toString())

    private fun displayName(uri: Uri): String? =
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }

    /** Runs [block] on the IO dispatcher, reporting storage failures as [FileAccessException]. */
    private suspend fun <T> access(writing: Boolean, block: suspend () -> T): T = withContext(Dispatchers.IO) {
        try {
            block()
        } catch (e: IOException) {
            throw FileAccessException(writing, e)
        } catch (e: SecurityException) {
            throw FileAccessException(writing, e)
        } catch (e: IllegalArgumentException) {
            // A location the provider does not know, e.g. a document deleted meanwhile.
            throw FileAccessException(writing, e)
        }
    }

    companion object {
        const val XLSX_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        const val CSV_TYPE = "text/csv"

        /** File managers and cloud storages label CSV files differently; plain text is offered too. */
        val CSV_TYPES = arrayOf(CSV_TYPE, "text/comma-separated-values", "application/csv", "text/plain")
    }
}
