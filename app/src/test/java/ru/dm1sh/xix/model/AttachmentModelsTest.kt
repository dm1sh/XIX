package ru.dm1sh.xix.model

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import ru.dm1sh.xix.model.attachments.Doc
import ru.dm1sh.xix.model.attachments.Video

class AttachmentModelsTest {

    @Test fun passesAccessKeyInsideVideoId() {
        assertEquals("-1_2_abc", Video(id = 2, ownerId = -1, accessKey = "abc").videoIdWithKey)
        assertEquals("-1_2", Video(id = 2, ownerId = -1).videoIdWithKey)
        assertEquals("-1_2", Video(id = 2, ownerId = -1, accessKey = "").videoIdWithKey)
    }

    @Test fun keepsDotBeforeDocExtension() {
        assertEquals("report.pdf", Doc(title = "report", ext = "pdf").fileName)
        assertEquals("report.pdf", Doc(title = "report.pdf", ext = "pdf").fileName)
        assertEquals("report", Doc(title = "report").fileName)
    }

    @Test fun showsOnlyOwnPictureOfChat() {
        val photo = Gson().fromJson(
                """{"photo_100":"https://example.com/100.jpg","photo_200":"https://example.com/200.jpg"}""",
                ChatPhoto::class.java
        ).asPhoto()!!
        assertEquals("https://example.com/200.jpg", photo.getMaxPhoto()?.url)
        assertEquals("https://example.com/200.jpg", photo.getOptimalPhoto()?.url)

        assertEquals("https://example.com/100.jpg", ChatPhoto("https://example.com/100.jpg").asPhoto()?.getMaxPhoto()?.url)
        assertNull(ChatPhoto().asPhoto())
        assertNull(ChatPhoto("https://vk.com/images/camera_100.png", "https://vk.com/images/camera_200.png").asPhoto())
    }
}
