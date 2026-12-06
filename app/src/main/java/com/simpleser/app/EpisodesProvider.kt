package com.simpleser.app

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.database.MatrixCursor
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.provider.DocumentsContract.Root
import android.provider.DocumentsProvider
import java.io.File
import java.io.FileNotFoundException

/**
 * Shows the downloaded episodes in Android's Files app, as a "simpleSER" location. Since
 * Android 11 file managers can't see the app's own folder (Android/data/…), so this is the
 * way to reach the files: play them with another app, share or delete them.
 *
 * The folder is the root; each finished download (`<hash>.mp3`) is a document named after
 * the episode's title. Files can be opened read-only and deleted; a deleted file is dropped
 * from the app's downloads the next time it reads them.
 */
class EpisodesProvider : DocumentsProvider() {

    private val dir: File? get() = context?.getExternalFilesDir(Downloads.DIR)

    override fun onCreate(): Boolean = true

    override fun queryRoots(projection: Array<out String>?): Cursor =
        MatrixCursor(projection ?: ROOT_COLUMNS).apply {
            newRow()
                .add(Root.COLUMN_ROOT_ID, ROOT_ID)
                .add(Root.COLUMN_DOCUMENT_ID, ROOT_DOC)
                .add(Root.COLUMN_TITLE, "simpleSER")
                .add(Root.COLUMN_SUMMARY, "Episodios descargados")
                .add(Root.COLUMN_FLAGS, Root.FLAG_LOCAL_ONLY or Root.FLAG_SUPPORTS_IS_CHILD)
                .add(Root.COLUMN_MIME_TYPES, "audio/mpeg")
                .add(Root.COLUMN_ICON, R.mipmap.ic_launcher)
                .add(Root.COLUMN_AVAILABLE_BYTES, dir?.usableSpace)
        }

    override fun queryDocument(documentId: String, projection: Array<out String>?): Cursor =
        MatrixCursor(projection ?: DOC_COLUMNS).apply {
            if (documentId == ROOT_DOC) addFolder(this) else addFile(this, fileOf(documentId), titles())
        }

    override fun queryChildDocuments(
        parentDocumentId: String,
        projection: Array<out String>?,
        sortOrder: String?,
    ): Cursor = MatrixCursor(projection ?: DOC_COLUMNS).apply {
        val titles = titles()
        episodeFiles().forEach { addFile(this, it, titles) }
    }

    override fun openDocument(documentId: String, mode: String, signal: CancellationSignal?): ParcelFileDescriptor {
        if (mode != "r") throw UnsupportedOperationException("Read only")
        return ParcelFileDescriptor.open(fileOf(documentId), ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun deleteDocument(documentId: String) {
        if (!fileOf(documentId).delete()) throw FileNotFoundException(documentId)
    }

    override fun isChildDocument(parentDocumentId: String, documentId: String): Boolean =
        parentDocumentId == ROOT_DOC && documentId != ROOT_DOC

    /** Finished downloads only: not the ones DownloadManager is still writing. */
    private fun episodeFiles(): List<File> =
        dir?.listFiles()?.filter { it.isFile && it.name.endsWith(".mp3") }.orEmpty()

    /** The document id is the file name; anything else (like "../x") is refused. */
    private fun fileOf(documentId: String): File {
        val file = dir?.let { File(it, documentId) }
        if (file == null || file.parentFile != dir || !file.name.endsWith(".mp3") || !file.isFile) {
            throw FileNotFoundException(documentId)
        }
        return file
    }

    private fun titles(): Map<String, String> = context?.let { Downloads(it).titlesByFile() }.orEmpty()

    private fun addFolder(cursor: MatrixCursor) {
        cursor.newRow()
            .add(Document.COLUMN_DOCUMENT_ID, ROOT_DOC)
            .add(Document.COLUMN_DISPLAY_NAME, "simpleSER")
            .add(Document.COLUMN_MIME_TYPE, Document.MIME_TYPE_DIR)
            .add(Document.COLUMN_FLAGS, 0)
            .add(Document.COLUMN_SIZE, null)
            .add(Document.COLUMN_LAST_MODIFIED, dir?.lastModified())
    }

    private fun addFile(cursor: MatrixCursor, file: File, titles: Map<String, String>) {
        cursor.newRow()
            .add(Document.COLUMN_DOCUMENT_ID, file.name)
            .add(Document.COLUMN_DISPLAY_NAME, titles[file.name]?.let(::displayName) ?: file.name)
            .add(Document.COLUMN_MIME_TYPE, "audio/mpeg")
            .add(Document.COLUMN_FLAGS, Document.FLAG_SUPPORTS_DELETE)
            .add(Document.COLUMN_SIZE, file.length())
            .add(Document.COLUMN_LAST_MODIFIED, file.lastModified())
    }

    companion object {
        const val AUTHORITY = "com.simpleser.app.documents"
        private const val ROOT_ID = "episodes"
        private const val ROOT_DOC = "episodes"

        private val ROOT_COLUMNS = arrayOf(
            Root.COLUMN_ROOT_ID, Root.COLUMN_DOCUMENT_ID, Root.COLUMN_TITLE, Root.COLUMN_SUMMARY,
            Root.COLUMN_FLAGS, Root.COLUMN_MIME_TYPES, Root.COLUMN_ICON, Root.COLUMN_AVAILABLE_BYTES,
        )
        private val DOC_COLUMNS = arrayOf(
            Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE,
            Document.COLUMN_FLAGS, Document.COLUMN_SIZE, Document.COLUMN_LAST_MODIFIED,
        )

        /** An episode title as a file name: no characters file systems refuse, ".mp3" at the end. */
        fun displayName(title: String): String {
            val clean = title.replace(Regex("""[\\/:*?"<>|\p{Cntrl}]+"""), " ")
                .replace(Regex("""\s+"""), " ").trim().take(120).trim()
            return clean.ifEmpty { "episodio" } + ".mp3"
        }

        /**
         * Opens the downloads in the Files app. Returns false if no app can show them
         * (some phones have no Files app that opens a location directly).
         */
        fun open(context: Context): Boolean {
            val root = Intent(Intent.ACTION_VIEW)
                .setDataAndType(DocumentsContract.buildRootUri(AUTHORITY, ROOT_ID), Root.MIME_TYPE_ITEM)
            val folder = Intent(Intent.ACTION_VIEW)
                .setDataAndType(DocumentsContract.buildDocumentUri(AUTHORITY, ROOT_DOC), Document.MIME_TYPE_DIR)
            for (intent in listOf(root, folder)) {
                try {
                    context.startActivity(intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                    return true
                } catch (e: ActivityNotFoundException) {
                    // try the next way
                }
            }
            return false
        }
    }
}
