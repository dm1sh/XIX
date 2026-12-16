package ru.dm1sh.xix.downloads

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.DocumentsContract
import android.widget.Toast
import ru.dm1sh.xix.R
import ru.dm1sh.xix.utils.showToast

/**
 * invisible screen that asks user for the folder to save downloads to
 * and starts the download that has been waiting for it
 */
class DownloadsFolderActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // the picker is already shown
        if (savedInstanceState != null) return

        val folder = Downloads.getFolder(this)
        if (folder != null && !intent.getBooleanExtra(ARG_CHOOSE, true)) {
            startDownload()
            close()
            return
        }

        val picker = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
                .addFlags(Downloads.FOLDER_FLAGS or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        if (folder != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            picker.putExtra(DocumentsContract.EXTRA_INITIAL_URI, Downloads.getFolderDocument(folder))
        }
        try {
            startActivityForResult(picker, REQUEST_FOLDER)
            showToast(this, R.string.downloads_choose_folder, Toast.LENGTH_LONG)
        } catch (e: ActivityNotFoundException) {
            showToast(this, R.string.downloads_no_folder_picker, Toast.LENGTH_LONG)
            close()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val folder = data?.data
        if (requestCode == REQUEST_FOLDER && resultCode == RESULT_OK && folder != null) {
            try {
                Downloads.setFolder(this, folder)
                startDownload()
            } catch (e: SecurityException) {
                showToast(this, R.string.download_folder_unavailable, Toast.LENGTH_LONG)
            }
        }
        close()
    }

    private fun startDownload() {
        val url = intent.getStringExtra(ARG_URL) ?: return
        val fileName = intent.getStringExtra(ARG_FILE_NAME) ?: return
        DownloadService.start(this, url, fileName, intent.getBooleanExtra(ARG_OPEN, false))
    }

    private fun close() {
        finish()
        overridePendingTransition(0, 0)
    }

    companion object {

        private const val REQUEST_FOLDER = 2906

        private const val ARG_URL = "url"
        private const val ARG_FILE_NAME = "fileName"
        private const val ARG_CHOOSE = "choose"
        private const val ARG_OPEN = "open"

        /**
         * @param url file to download when the folder is known, nothing if null
         * @param choose false to ask for the folder only if there is none
         * @param open true to show the downloaded file when it is saved
         */
        fun createIntent(
                context: Context,
                url: String? = null,
                fileName: String? = null,
                choose: Boolean = true,
                open: Boolean = false
        ) = Intent(context, DownloadsFolderActivity::class.java).apply {
            putExtra(ARG_URL, url)
            putExtra(ARG_FILE_NAME, fileName)
            putExtra(ARG_CHOOSE, choose)
            putExtra(ARG_OPEN, open)
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        fun launch(context: Context, url: String? = null, fileName: String? = null, open: Boolean = false) {
            context.startActivity(createIntent(context, url, fileName, open = open))
        }
    }
}
