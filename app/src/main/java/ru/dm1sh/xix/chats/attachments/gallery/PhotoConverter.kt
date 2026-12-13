package ru.dm1sh.xix.chats.attachments.gallery

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.os.Build
import androidx.annotation.RequiresApi
import ru.dm1sh.xix.lg.L
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * vk accepts only jpeg, png and gif as photos.
 * other images, like webp or heic, are converted to jpeg to be sent as photos
 */
object PhotoConverter {

    private const val TAG = "photo converter"

    private const val MIME_JPEG = "image/jpeg"
    private const val MIME_PNG = "image/png"
    private const val MIME_GIF = "image/gif"

    private const val EXTENSION_JPEG = "jpg"

    /**
     * vk does not keep photos larger than this
     */
    private const val MAX_SIDE = 2560
    private const val JPEG_QUALITY = 92

    private const val HEADER_SIZE = 32
    private const val WEBP_FLAGS_POS = 20
    private const val WEBP_FLAG_ANIMATION = 0x02

    enum class Format {
        /**
         * can be uploaded as a photo as is
         */
        ACCEPTED,

        /**
         * should be converted to be uploaded as a photo
         */
        CONVERTIBLE,

        /**
         * would lose its animation as a photo
         */
        ANIMATED,
        NOT_IMAGE
    }

    /**
     * takes time, should not be called on main thread
     *
     * @return file that can be uploaded as a photo: [file] itself or jpeg that replaces it.
     * null if the file can be sent only as a document
     */
    fun prepare(file: File): File? = when (getFormat(file)) {
        Format.ACCEPTED -> file
        Format.CONVERTIBLE -> convertToJpeg(file)
        Format.ANIMATED, Format.NOT_IMAGE -> null
    }

    /**
     * @param imageMimeType type of the image the file contains, null if there is no image
     * @param header first bytes of the file
     */
    internal fun getFormat(imageMimeType: String?, header: ByteArray): Format = when {
        imageMimeType == null -> Format.NOT_IMAGE
        imageMimeType.equals(MIME_GIF, ignoreCase = true) -> Format.ANIMATED
        imageMimeType.equals(MIME_JPEG, ignoreCase = true)
                || imageMimeType.equals(MIME_PNG, ignoreCase = true) -> Format.ACCEPTED
        isAnimatedWebp(header) -> Format.ANIMATED
        else -> Format.CONVERTIBLE
    }

    internal fun isAnimatedWebp(header: ByteArray): Boolean {
        if (header.size <= WEBP_FLAGS_POS) return false

        val isExtendedWebp = header.hasAscii(0, "RIFF")
                && header.hasAscii(8, "WEBP")
                && header.hasAscii(12, "VP8X")
        return isExtendedWebp && (header[WEBP_FLAGS_POS].toInt() and WEBP_FLAG_ANIMATION) != 0
    }

    /**
     * @return size of the image that fits into [maxSide] and keeps its proportions
     */
    internal fun getTargetSize(width: Int, height: Int, maxSide: Int): Pair<Int, Int> {
        val side = max(width, height)
        if (side <= maxSide) return width to height

        val scale = maxSide.toFloat() / side
        return max(1, (width * scale).roundToInt()) to max(1, (height * scale).roundToInt())
    }

    /**
     * @return the least power of two the image should be reduced by to fit into [maxSide]
     */
    internal fun getSampleSize(width: Int, height: Int, maxSide: Int): Int {
        var sampleSize = 1
        while (max(width, height) / sampleSize > maxSide) {
            sampleSize *= 2
        }
        return sampleSize
    }

    internal fun getJpegName(name: String): String {
        val baseName = name.substringBeforeLast('.').ifEmpty { name }
        return "$baseName.$EXTENSION_JPEG"
    }

    private fun getFormat(file: File): Format = try {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, options)
        val mimeType = options.outMimeType?.takeIf { options.outWidth > 0 && options.outHeight > 0 }
        getFormat(mimeType, readHeader(file))
    } catch (e: Exception) {
        L.tag(TAG).throwable(e).log("unable to get format of file")
        Format.NOT_IMAGE
    }

    private fun readHeader(file: File): ByteArray {
        val header = ByteArray(HEADER_SIZE)
        val count = file.inputStream().use { it.read(header) }
        return header.copyOf(max(0, count))
    }

    /**
     * @return jpeg that is created instead of [file], null if it is not converted
     */
    private fun convertToJpeg(file: File): File? {
        val jpeg = createFile(file.parentFile ?: return null, getJpegName(file.name))
        try {
            val bitmap = when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> Decoder.decode(file, MAX_SIDE)
                else -> decode(file, MAX_SIDE)
            }
            if (bitmap != null && writeJpeg(bitmap, jpeg) && jpeg.length() != 0L) {
                file.delete()
                return jpeg
            }
            L.tag(TAG).warn().log("unable to convert .${file.extension} image")
        } catch (e: Throwable) {
            // out of memory is expected here too
            L.tag(TAG).throwable(e).log("unable to convert .${file.extension} image")
        }
        jpeg.delete()
        return null
    }

    private fun decode(file: File, maxSide: Int): Bitmap? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, options)
        options.inSampleSize = getSampleSize(options.outWidth, options.outHeight, maxSide)
        options.inJustDecodeBounds = false
        return BitmapFactory.decodeFile(file.absolutePath, options)
    }

    /**
     * jpeg has no transparency, transparent parts become white
     */
    private fun writeJpeg(bitmap: Bitmap, file: File): Boolean {
        val opaque = when {
            bitmap.hasAlpha() -> Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
                    .also { result ->
                        val canvas = Canvas(result)
                        canvas.drawColor(Color.WHITE)
                        canvas.drawBitmap(bitmap, 0f, 0f, null)
                        bitmap.recycle()
                    }
            else -> bitmap
        }
        try {
            return FileOutputStream(file).use { output ->
                opaque.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
            }
        } finally {
            opaque.recycle()
        }
    }

    private fun createFile(dir: File, name: String): File {
        var file = File(dir, name)
        var index = 1
        while (file.exists()) {
            file = File(dir, "${index++}_$name")
        }
        return file
    }

    private fun ByteArray.hasAscii(pos: Int, text: String) =
            text.indices.all { this[pos + it] == text[it].code.toByte() }

    /**
     * unlike bitmap factory, it rotates the image the way it should be shown
     */
    @RequiresApi(Build.VERSION_CODES.P)
    private object Decoder {

        fun decode(file: File, maxSide: Int): Bitmap =
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
                    val (width, height) = getTargetSize(info.size.width, info.size.height, maxSide)
                    decoder.setTargetSize(width, height)
                    // hardware bitmaps can't be drawn on canvas
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
    }
}
