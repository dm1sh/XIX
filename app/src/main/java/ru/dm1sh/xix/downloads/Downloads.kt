package ru.dm1sh.xix.downloads

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import ru.dm1sh.xix.managers.Prefs

/**
 * saves files with storage access framework: user chooses a folder once
 * and the app writes only there, no storage permissions are needed
 */
object Downloads {

    const val FOLDER_FLAGS = Intent.FLAG_GRANT_READ_URI_PERMISSION or
            Intent.FLAG_GRANT_WRITE_URI_PERMISSION

    private const val EXTERNAL_STORAGE = "com.android.externalstorage.documents"

    /**
     * saves the file from [url] to the folder for downloads,
     * asks to choose the folder first if there is none
     *
     * @param open true to show the file in an app that can view it when it is saved
     */
    fun download(context: Context, url: String, fileName: String, open: Boolean = false) {
        if (getFolder(context) != null) {
            DownloadService.start(context, url, fileName, open)
        } else {
            DownloadsFolderActivity.launch(context, url, fileName, open)
        }
    }

    /**
     * @return the folder for downloads if the app is still allowed to write to it
     */
    fun getFolder(context: Context): Uri? {
        val folder = Prefs.downloadsFolder
                .takeIf { it.isNotEmpty() }
                ?.let(Uri::parse)
                ?: return null
        val writable = context.contentResolver.persistedUriPermissions
                .any { it.uri == folder && it.isWritePermission }
        return folder.takeIf { writable }
    }

    /**
     * remembers [folder] returned by the system folder picker
     */
    fun setFolder(context: Context, folder: Uri) {
        val resolver = context.contentResolver
        resolver.takePersistableUriPermission(folder, FOLDER_FLAGS)

        val previous = Prefs.downloadsFolder
        Prefs.downloadsFolder = folder.toString()
        if (previous.isNotEmpty() && previous != folder.toString()) {
            try {
                resolver.releasePersistableUriPermission(Uri.parse(previous), FOLDER_FLAGS)
            } catch (e: SecurityException) {
                // has been revoked already
            }
        }
    }

    /**
     * @return document of [folder] to create files in or to open the picker at
     */
    fun getFolderDocument(folder: Uri): Uri =
            DocumentsContract.buildDocumentUriUsingTree(folder, DocumentsContract.getTreeDocumentId(folder))

    fun getFolderName(context: Context): String? {
        val folder = getFolder(context) ?: return null
        val id = DocumentsContract.getTreeDocumentId(folder)
        return when (folder.authority) {
            // looks like "primary:Download/xix"
            EXTERNAL_STORAGE -> id.substringAfter(':').ifEmpty { id }
            else -> queryName(context, folder) ?: id
        }
    }

    private fun queryName(context: Context, folder: Uri): String? = try {
        val columns = arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        context.contentResolver.query(getFolderDocument(folder), columns, null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    } catch (e: Exception) {
        null
    }
}
