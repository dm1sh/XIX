package ru.dm1sh.xix.downloads

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.webkit.MimeTypeMap
import ru.dm1sh.xix.R
import ru.dm1sh.xix.lg.L
import ru.dm1sh.xix.managers.Prefs
import ru.dm1sh.xix.utils.showToast

/**
 * saves files with storage access framework: user chooses a folder once
 * and the app writes only there, no storage permissions are needed
 */
object Downloads {

    const val FOLDER_FLAGS = Intent.FLAG_GRANT_READ_URI_PERMISSION or
            Intent.FLAG_GRANT_WRITE_URI_PERMISSION

    /**
     * progress of a download that waits for its turn or has no known size
     */
    const val PROGRESS_UNKNOWN = -1

    private const val TAG = "downloads"
    private const val EXTERNAL_STORAGE = "com.android.externalstorage.documents"
    private const val SAVED_FILES = "savedFiles"
    private const val DEFAULT_MIME_TYPE = "application/octet-stream"

    private val server = Regex("^[A-Za-z][A-Za-z0-9+.-]*://[^/?#]*")

    private val progress = HashMap<String, Int>()
    private val progressListeners = ArrayList<(String) -> Unit>()

    /**
     * saves the file from [url] to the folder for downloads,
     * asks to choose the folder first if there is none.
     * the file that is already there is not downloaded again
     *
     * @param open true to show the file in an app that can view it when it is saved
     */
    fun download(context: Context, url: String, fileName: String, open: Boolean = false) {
        val saved = getSaved(context, getKey(url))
        when {
            saved != null && open -> open(context, saved, fileName)
            saved != null -> showToast(context, R.string.download_already_saved)
            getFolder(context) != null -> DownloadService.start(context, url, fileName, open)
            else -> DownloadsFolderActivity.launch(context, url, fileName, open)
        }
    }

    /**
     * @return what tells files apart: address of the file without server and params,
     * that may differ for the same file
     */
    fun getKey(url: String): String = url
            .substringBefore('#')
            .substringBefore('?')
            .replace(server, "")
            .ifEmpty { url }

    /**
     * @return the downloaded file with [key] if it is still in its place
     */
    fun getSaved(context: Context, key: String): Uri? {
        val savedFiles = getSavedFiles(context)
        val file = savedFiles.getString(key, null)?.let(Uri::parse) ?: return null
        if (exists(context, file)) return file

        savedFiles.edit().remove(key).apply()
        return null
    }

    fun setSaved(context: Context, key: String, file: Uri) {
        getSavedFiles(context).edit().putString(key, file.toString()).apply()
    }

    /**
     * shows [file] in an app that can view it
     */
    fun open(context: Context, file: Uri, fileName: String) {
        try {
            context.startActivity(createViewIntent(context, file, fileName))
        } catch (e: ActivityNotFoundException) {
            showToast(context, R.string.download_no_app_to_open)
        } catch (e: Exception) {
            L.tag(TAG).throwable(e).log("can't open downloaded file")
        }
    }

    fun createViewIntent(context: Context, file: Uri, fileName: String): Intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(file, context.contentResolver.getType(file) ?: getMimeType(fileName))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)

    fun getMimeType(fileName: String): String {
        val extension = fileName.substringAfterLast('.', "").lowercase()
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension) ?: DEFAULT_MIME_TYPE
    }

    /**
     * @return percent of the download of the file with [key], [PROGRESS_UNKNOWN]
     * or null if the file is not being downloaded
     */
    fun getProgress(key: String): Int? = progress[key]

    /**
     * is called on the main thread only, as well as listeners are
     *
     * @param percent null when the download is over
     */
    fun setProgress(key: String, percent: Int?) {
        if (percent != null) {
            progress[key] = percent
        } else {
            progress.remove(key)
        }
        progressListeners.toList().forEach { it(key) }
    }

    /**
     * @param listener gets the key of the file which progress has changed
     */
    fun addProgressListener(listener: (String) -> Unit) {
        progressListeners.add(listener)
    }

    fun removeProgressListener(listener: (String) -> Unit) {
        progressListeners.remove(listener)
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

    private fun getSavedFiles(context: Context) =
            context.applicationContext.getSharedPreferences(SAVED_FILES, Context.MODE_PRIVATE)

    /**
     * the file may be removed or the app may be not allowed to read the folder anymore
     */
    private fun exists(context: Context, file: Uri): Boolean = try {
        val columns = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
        context.contentResolver.query(file, columns, null, null, null)?.use { it.count > 0 } ?: false
    } catch (e: Exception) {
        false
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
