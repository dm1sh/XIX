package ru.dm1sh.xix.downloads

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.DocumentsContract
import android.webkit.MimeTypeMap
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import okhttp3.OkHttpClient
import okhttp3.Request
import ru.dm1sh.xix.R
import ru.dm1sh.xix.lg.L
import ru.dm1sh.xix.utils.NotificationChannels
import ru.dm1sh.xix.utils.showToast
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * downloads files one by one into the folder for downloads
 */
class DownloadService : Service() {

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    private val client by lazy {
        OkHttpClient.Builder()
                .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .build()
    }
    private val notificationManager by lazy {
        getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    private var pendingCount = 0
    private var lastStartId = 0

    @Volatile
    private var currentFileName: String? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastStartId = startId
        val url = intent?.getStringExtra(ARG_URL)
        val fileName = intent?.getStringExtra(ARG_FILE_NAME)
        val open = intent?.getBooleanExtra(ARG_OPEN, false) ?: false

        // the service is started as a foreground one, so it must become such on every start
        startForeground(PROGRESS_ID, createProgressNotification(currentFileName ?: fileName.orEmpty()))
        if (url == null || fileName == null) {
            stopIfIdle()
            return START_NOT_STICKY
        }

        pendingCount++
        executor.execute {
            download(url, fileName, open)
            mainHandler.post {
                pendingCount--
                stopIfIdle()
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        executor.shutdown()
        super.onDestroy()
    }

    private fun stopIfIdle() {
        if (pendingCount == 0) {
            stopForeground(true)
            stopSelf(lastStartId)
        }
    }

    private fun download(url: String, fileName: String, open: Boolean) {
        currentFileName = fileName
        notificationManager.notify(PROGRESS_ID, createProgressNotification(fileName))

        val wakeLock = (getSystemService(Context.POWER_SERVICE) as PowerManager)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)
        wakeLock.acquire(WAKE_LOCK_TIMEOUT)
        val notification = try {
            val file = save(url, fileName)
            if (open) openFile(fileName, file)
            createCompletedNotification(fileName, file)
        } catch (e: FolderUnavailableException) {
            L.tag(TAG).throwable(e).log("can't write to the folder")
            createFailedNotification(url, fileName, open, R.string.download_folder_unavailable, chooseFolder = true)
        } catch (e: Exception) {
            L.tag(TAG).throwable(e).log("download failed")
            createFailedNotification(url, fileName, open, R.string.download_failed, chooseFolder = false)
        } finally {
            if (wakeLock.isHeld) wakeLock.release()
            currentFileName = null
        }
        notificationManager.notify(RESULT_TAG, getResultId(url, fileName), notification)
    }

    /**
     * @return created file
     */
    private fun save(url: String, fileName: String): Uri {
        val folder = Downloads.getFolder(this) ?: throw FolderUnavailableException()

        return client.newCall(Request.Builder().url(url).build()).execute().use { response ->
            val body = response.body
            if (!response.isSuccessful || body == null) {
                throw IOException("unexpected response ${response.code}")
            }

            val file = createFile(folder, fileName)
            try {
                val output = contentResolver.openOutputStream(file)
                        ?: throw IOException("can't open the created file")
                output.use { copy(fileName, body.byteStream(), it, body.contentLength()) }
            } catch (e: Exception) {
                deleteUnfinished(file)
                throw e
            }
            file
        }
    }

    /**
     * shows the file in an app that can view it. the system does not allow it
     * when user has left the app, then the file is opened from the notification
     */
    private fun openFile(fileName: String, file: Uri) {
        try {
            startActivity(createViewIntent(fileName, file))
        } catch (e: ActivityNotFoundException) {
            mainHandler.post { showToast(this, R.string.download_no_app_to_open) }
        } catch (e: Exception) {
            L.tag(TAG).throwable(e).log("can't open downloaded file")
        }
    }

    private fun createViewIntent(fileName: String, file: Uri) = Intent(Intent.ACTION_VIEW)
            .setDataAndType(file, contentResolver.getType(file) ?: getMimeType(fileName))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)

    private fun createFile(folder: Uri, fileName: String): Uri {
        val file = try {
            DocumentsContract.createDocument(
                    contentResolver, Downloads.getFolderDocument(folder), getMimeType(fileName), fileName)
        } catch (e: Exception) {
            throw FolderUnavailableException(e)
        }
        return file ?: throw FolderUnavailableException()
    }

    private fun deleteUnfinished(file: Uri) {
        try {
            DocumentsContract.deleteDocument(contentResolver, file)
        } catch (e: Exception) {
            L.tag(TAG).throwable(e).log("can't delete unfinished file")
        }
    }

    private fun copy(fileName: String, input: InputStream, output: OutputStream, totalSize: Long) {
        val buffer = ByteArray(BUFFER_SIZE)
        var copiedSize = 0L
        var lastUpdate = 0L
        while (true) {
            val count = input.read(buffer)
            if (count == -1) break

            output.write(buffer, 0, count)
            copiedSize += count

            val now = SystemClock.elapsedRealtime()
            if (totalSize > 0 && now - lastUpdate >= PROGRESS_INTERVAL) {
                lastUpdate = now
                val percent = (copiedSize * 100 / totalSize).toInt().coerceIn(0, 100)
                notificationManager.notify(PROGRESS_ID, createProgressNotification(fileName, percent))
            }
        }
        output.flush()
    }

    private fun getMimeType(fileName: String): String {
        val extension = fileName.substringAfterLast('.', "").lowercase()
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension) ?: DEFAULT_MIME_TYPE
    }

    private fun createProgressNotification(fileName: String, percent: Int? = null): Notification =
            NotificationCompat.Builder(this, NotificationChannels.downloads.id)
                    .setContentTitle(fileName)
                    .setContentText(getString(R.string.download_in_progress))
                    .setSmallIcon(android.R.drawable.stat_sys_download)
                    .setProgress(100, percent ?: 0, percent == null)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setPriority(NotificationCompat.PRIORITY_LOW)
                    .setCategory(NotificationCompat.CATEGORY_PROGRESS)
                    .build()

    private fun createCompletedNotification(fileName: String, file: Uri): Notification {
        val viewIntent = createViewIntent(fileName, file)
        return createResultNotification(fileName, R.string.download_completed, viewIntent, file.hashCode())
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .build()
    }

    private fun createFailedNotification(
            url: String,
            fileName: String,
            open: Boolean,
            text: Int,
            chooseFolder: Boolean
    ): Notification {
        val retryIntent = DownloadsFolderActivity.createIntent(this, url, fileName, chooseFolder, open)
        return createResultNotification(fileName, text, retryIntent, getResultId(url, fileName))
                .setSmallIcon(android.R.drawable.stat_notify_error)
                .build()
    }

    private fun createResultNotification(
            fileName: String,
            text: Int,
            intent: Intent,
            requestCode: Int
    ): NotificationCompat.Builder {
        // intents of different files differ only by extras, request code keeps them apart
        val pendingIntent = PendingIntent.getActivity(
                this, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, NotificationChannels.downloads.id)
                .setContentTitle(fileName)
                .setContentText(getString(text))
                .setStyle(NotificationCompat.BigTextStyle().bigText(getString(text)))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
    }

    private fun getResultId(url: String, fileName: String) = 31 * url.hashCode() + fileName.hashCode()

    private class FolderUnavailableException(cause: Throwable? = null) : IOException(cause)

    companion object {

        private const val TAG = "downloads"

        private const val ARG_URL = "url"
        private const val ARG_FILE_NAME = "fileName"
        private const val ARG_OPEN = "open"

        private const val PROGRESS_ID = 3677
        private const val RESULT_TAG = "download"

        private const val TIMEOUT_SECONDS = 60L
        private const val BUFFER_SIZE = 64 * 1024
        private const val PROGRESS_INTERVAL = 500L
        private const val DEFAULT_MIME_TYPE = "application/octet-stream"

        private const val WAKE_LOCK_TAG = "xix:downloads"
        private const val WAKE_LOCK_TIMEOUT = 60 * 60 * 1000L

        /**
         * @param open true to show the file in an app that can view it when it is saved
         */
        fun start(context: Context, url: String, fileName: String, open: Boolean = false) {
            val intent = Intent(context, DownloadService::class.java).apply {
                putExtra(ARG_URL, url)
                putExtra(ARG_FILE_NAME, fileName)
                putExtra(ARG_OPEN, open)
            }
            ContextCompat.startForegroundService(context, intent)
            showToast(context, R.string.download_started)
        }
    }
}
