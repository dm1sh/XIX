package ru.dm1sh.xix.chats.attachments.gallery

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.ext.SdkExtensions
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.annotation.RequiresApi
import androidx.fragment.app.Fragment
import ru.dm1sh.xix.R
import ru.dm1sh.xix.chats.attachments.gallery.model.DeviceItem
import ru.dm1sh.xix.data.utils.FileUtils
import ru.dm1sh.xix.lg.L
import ru.dm1sh.xix.utils.CacheFileUtils
import ru.dm1sh.xix.utils.showError
import java.io.File

/**
 * picks files from device with system pickers, so no storage permission is needed.
 * the rest of the app works with paths, so picked files are copied to cache
 */
object DevicePicker {

    private const val TAG = "device picker"

    /**
     * vk doesn't allow more attachments in one message
     */
    private const val MAX_COUNT = 10
    private const val MAX_NAME_LENGTH = 100

    private const val MIME_ANY = "*/*"
    private const val MIME_IMAGE = "image/*"
    private const val MIME_VIDEO = "video/*"
    private const val MIME_GIF = "image/gif"

    /**
     * opens system photo picker, or file picker limited to media if there is no one
     */
    fun pickMedia(fragment: Fragment, requestCode: Int, multiple: Boolean = true, onlyImages: Boolean = false) {
        val mimeTypes = if (onlyImages) arrayOf(MIME_IMAGE) else arrayOf(MIME_IMAGE, MIME_VIDEO)
        val intents = arrayListOf<Intent>()
        if (isPhotoPickerAvailable()) {
            intents.add(photoPickerIntent(multiple, onlyImages))
        }
        intents.add(filesIntent(Intent.ACTION_OPEN_DOCUMENT, multiple, mimeTypes))
        intents.add(filesIntent(Intent.ACTION_GET_CONTENT, multiple, mimeTypes))
        launch(fragment, requestCode, intents)
    }

    fun pickFiles(fragment: Fragment, requestCode: Int, multiple: Boolean = true) {
        launch(fragment, requestCode, listOf(
                filesIntent(Intent.ACTION_OPEN_DOCUMENT, multiple),
                filesIntent(Intent.ACTION_GET_CONTENT, multiple)
        ))
    }

    /**
     * @return everything the user has picked
     */
    fun getUris(data: Intent?): List<Uri> {
        val uris = linkedSetOf<Uri>()
        data?.clipData?.also { clipData ->
            for (i in 0 until clipData.itemCount) {
                clipData.getItemAt(i)?.uri?.also { uris.add(it) }
            }
        }
        data?.data?.also { uris.add(it) }
        return uris.toList()
    }

    /**
     * copies picked files to cache. takes time, should not be called on main thread
     *
     * @param asDocs if false, images and videos are attached as media.
     * the images vk does not accept as photos are converted for that
     * @return items for files that are copied successfully
     */
    fun copyToCache(context: Context, uris: List<Uri>, asDocs: Boolean = false): List<DeviceItem> {
        val dir = File(File(context.cacheDir, CacheFileUtils.DIR_FILES), "${System.currentTimeMillis()}")
        dir.mkdirs()
        return uris.mapNotNull { uri ->
            val mimeType = try {
                context.contentResolver.getType(uri)
            } catch (e: Exception) {
                null
            }
            val file = createFile(dir, getName(context, uri, mimeType))
            if (FileUtils.writeToFileFromContentUri(context, file, uri) && file.length() != 0L) {
                val type = getType(mimeType, asDocs)
                // the type of the picked file may be unknown or wrong, the content is what matters
                val photo = when {
                    asDocs || type == DeviceItem.Type.VIDEO -> null
                    else -> PhotoConverter.prepare(file)
                }
                when {
                    photo != null -> DeviceItem(System.currentTimeMillis(), photo.absolutePath, DeviceItem.Type.PHOTO)
                    else -> DeviceItem(System.currentTimeMillis(), file.absolutePath, getNotPhotoType(type))
                }
            } else {
                L.tag(TAG).warn().log("unable to copy file of type $mimeType")
                file.delete()
                null
            }
        }
    }

    /**
     * removes the copy of picked file when it is not needed anymore
     */
    fun deleteFromCache(context: Context?, path: String) {
        context ?: return
        val file = File(path)
        val dir = file.parentFile ?: return
        if (dir.parentFile != File(context.cacheDir, CacheFileUtils.DIR_FILES)) return

        file.delete()
        // succeeds only for the last file
        dir.delete()
    }

    internal fun getType(mimeType: String?, asDocs: Boolean): DeviceItem.Type = when {
        asDocs || mimeType == null -> DeviceItem.Type.DOC
        // would lose its animation as a photo
        mimeType.equals(MIME_GIF, ignoreCase = true) -> DeviceItem.Type.DOC
        mimeType.startsWith("image/", ignoreCase = true) -> DeviceItem.Type.PHOTO
        mimeType.startsWith("video/", ignoreCase = true) -> DeviceItem.Type.VIDEO
        else -> DeviceItem.Type.DOC
    }

    /**
     * @return type of the file that can't be uploaded as a photo
     */
    internal fun getNotPhotoType(type: DeviceItem.Type) = when (type) {
        DeviceItem.Type.PHOTO -> DeviceItem.Type.DOC
        else -> type
    }

    /**
     * @return name that is safe to be used for a file in cache
     */
    internal fun getSafeName(name: String?, extension: String?): String {
        var safeName = name.orEmpty()
                .substringAfterLast('/')
                .substringAfterLast('\\')
                .filter { it >= ' ' }
                .trim()
                .takeLast(MAX_NAME_LENGTH)
                .trimStart('.')
        if (safeName.isEmpty()) {
            safeName = "file"
        }
        if ('.' !in safeName && !extension.isNullOrBlank()) {
            safeName += ".$extension"
        }
        return safeName
    }

    private fun getName(context: Context, uri: Uri, mimeType: String?): String {
        var name: String? = null
        try {
            context.contentResolver
                    .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            name = cursor.getString(0)
                        }
                    }
        } catch (e: Exception) {
            L.tag(TAG).throwable(e).log("unable to get name of file")
        }
        val extension = mimeType?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
        return getSafeName(name ?: uri.lastPathSegment, extension)
    }

    private fun createFile(dir: File, name: String): File {
        var file = File(dir, name)
        var index = 1
        while (file.exists()) {
            file = File(dir, "${index++}_$name")
        }
        return file
    }

    private fun launch(fragment: Fragment, requestCode: Int, intents: List<Intent>) {
        for (intent in intents) {
            try {
                fragment.startActivityForResult(intent, requestCode)
                return
            } catch (e: ActivityNotFoundException) {
                L.tag(TAG).warn().log("no activity for ${intent.action}")
            }
        }
        showError(fragment.context, R.string.unable_to_pick_file)
    }

    private fun photoPickerIntent(multiple: Boolean, onlyImages: Boolean) =
            Intent(MediaStore.ACTION_PICK_IMAGES).apply {
                if (onlyImages) {
                    type = MIME_IMAGE
                }
                if (multiple && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    putExtra(MediaStore.EXTRA_PICK_IMAGES_MAX, PhotoPicker.getMaxCount(MAX_COUNT))
                }
            }

    private fun filesIntent(action: String, multiple: Boolean, mimeTypes: Array<String>? = null) =
            Intent(action).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                if (mimeTypes?.size == 1) {
                    type = mimeTypes[0]
                } else {
                    type = MIME_ANY
                    mimeTypes?.also { putExtra(Intent.EXTRA_MIME_TYPES, it) }
                }
                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, multiple)
            }

    private fun isPhotoPickerAvailable() = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> true
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> PhotoPicker.isBackported()
        else -> false
    }

    /**
     * photo picker has come with android 13 and is brought to android 11 and 12 by system updates
     */
    @RequiresApi(Build.VERSION_CODES.R)
    private object PhotoPicker {

        fun isBackported() = SdkExtensions.getExtensionVersion(Build.VERSION_CODES.R) >= 2

        fun getMaxCount(desired: Int) = try {
            minOf(desired, MediaStore.getPickImagesMaxLimit())
        } catch (e: Throwable) {
            desired
        }
    }
}
