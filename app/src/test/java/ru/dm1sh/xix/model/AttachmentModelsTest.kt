package ru.dm1sh.xix.model

import org.junit.Assert.assertEquals
import org.junit.Test
import ru.dm1sh.xix.model.attachments.Video

class AttachmentModelsTest {

    @Test fun passesAccessKeyInsideVideoId() {
        assertEquals("-1_2_abc", Video(id = 2, ownerId = -1, accessKey = "abc").videoIdWithKey)
        assertEquals("-1_2", Video(id = 2, ownerId = -1).videoIdWithKey)
        assertEquals("-1_2", Video(id = 2, ownerId = -1, accessKey = "").videoIdWithKey)
    }
}
