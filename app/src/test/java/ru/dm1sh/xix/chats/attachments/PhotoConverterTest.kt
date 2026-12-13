package ru.dm1sh.xix.chats.attachments

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.dm1sh.xix.chats.attachments.gallery.PhotoConverter
import ru.dm1sh.xix.chats.attachments.gallery.PhotoConverter.Format

class PhotoConverterTest {

    @Test fun jpegAndPngAreAccepted() {
        assertEquals(Format.ACCEPTED, PhotoConverter.getFormat("image/jpeg", ByteArray(32)))
        assertEquals(Format.ACCEPTED, PhotoConverter.getFormat("image/png", ByteArray(32)))
        assertEquals(Format.ACCEPTED, PhotoConverter.getFormat("IMAGE/JPEG", ByteArray(0)))
    }

    @Test fun otherImagesAreConverted() {
        assertEquals(Format.CONVERTIBLE, PhotoConverter.getFormat("image/webp", webp("VP8 ", 0)))
        assertEquals(Format.CONVERTIBLE, PhotoConverter.getFormat("image/webp", webp("VP8L", 0)))
        assertEquals(Format.CONVERTIBLE, PhotoConverter.getFormat("image/webp", webp("VP8X", 0x10)))
        assertEquals(Format.CONVERTIBLE, PhotoConverter.getFormat("image/heif", ByteArray(32)))
        assertEquals(Format.CONVERTIBLE, PhotoConverter.getFormat("image/bmp", ByteArray(2)))
    }

    @Test fun animatedImagesAreNotPhotos() {
        assertEquals(Format.ANIMATED, PhotoConverter.getFormat("image/gif", ByteArray(32)))
        assertEquals(Format.ANIMATED, PhotoConverter.getFormat("image/webp", webp("VP8X", 0x02)))
        assertEquals(Format.ANIMATED, PhotoConverter.getFormat("image/webp", webp("VP8X", 0x12)))
    }

    @Test fun filesWithoutImageAreNotPhotos() {
        assertEquals(Format.NOT_IMAGE, PhotoConverter.getFormat(null, ByteArray(32)))
        assertEquals(Format.NOT_IMAGE, PhotoConverter.getFormat(null, webp("VP8X", 0x02)))
    }

    @Test fun animatedWebpIsDetected() {
        assertTrue(PhotoConverter.isAnimatedWebp(webp("VP8X", 0x02)))

        assertFalse(PhotoConverter.isAnimatedWebp(webp("VP8X", 0x2c)))
        assertFalse(PhotoConverter.isAnimatedWebp(webp("VP8 ", 0x02)))
        assertFalse(PhotoConverter.isAnimatedWebp(webp("VP8X", 0x02).copyOf(20)))
        assertFalse(PhotoConverter.isAnimatedWebp(ByteArray(0)))
        assertFalse(PhotoConverter.isAnimatedWebp(ByteArray(32) { 0x02 }))
    }

    @Test fun targetSizeFitsIntoMaxSide() {
        assertEquals(800 to 600, PhotoConverter.getTargetSize(800, 600, 2560))
        assertEquals(2560 to 2560, PhotoConverter.getTargetSize(2560, 2560, 2560))
        assertEquals(2560 to 1920, PhotoConverter.getTargetSize(4000, 3000, 2560))
        assertEquals(1280 to 2560, PhotoConverter.getTargetSize(3000, 6000, 2560))
        assertEquals(2560 to 1, PhotoConverter.getTargetSize(100000, 10, 2560))
    }

    @Test fun sampleSizeFitsIntoMaxSide() {
        assertEquals(1, PhotoConverter.getSampleSize(800, 600, 2560))
        assertEquals(1, PhotoConverter.getSampleSize(2560, 2560, 2560))
        assertEquals(2, PhotoConverter.getSampleSize(4000, 3000, 2560))
        assertEquals(4, PhotoConverter.getSampleSize(3000, 6000, 2560))
        assertEquals(1, PhotoConverter.getSampleSize(0, 0, 2560))
    }

    @Test fun jpegNameReplacesExtension() {
        assertEquals("sticker.jpg", PhotoConverter.getJpegName("sticker.webp"))
        assertEquals("my.photo.jpg", PhotoConverter.getJpegName("my.photo.heic"))
        assertEquals("file.jpg", PhotoConverter.getJpegName("file"))
        assertEquals("photo.jpg", PhotoConverter.getJpegName("photo.jpg"))
    }

    /**
     * @return header of webp file with the given first chunk and its first byte
     */
    private fun webp(chunk: String, flags: Int): ByteArray {
        val header = ByteArray(32)
        "RIFF".forEachIndexed { index, char -> header[index] = char.code.toByte() }
        "WEBP".forEachIndexed { index, char -> header[8 + index] = char.code.toByte() }
        chunk.forEachIndexed { index, char -> header[12 + index] = char.code.toByte() }
        header[20] = flags.toByte()
        return header
    }
}
