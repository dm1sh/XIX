package ru.dm1sh.xix.chats.attachments

import org.junit.Assert.assertEquals
import org.junit.Test
import ru.dm1sh.xix.chats.attachments.gallery.DevicePicker
import ru.dm1sh.xix.chats.attachments.gallery.model.DeviceItem

class DevicePickerTest {

    @Test fun mediaIsAttachedByItsType() {
        assertEquals(DeviceItem.Type.PHOTO, DevicePicker.getType("image/jpeg", asDocs = false))
        assertEquals(DeviceItem.Type.PHOTO, DevicePicker.getType("image/heic", asDocs = false))
        assertEquals(DeviceItem.Type.VIDEO, DevicePicker.getType("video/mp4", asDocs = false))
        // gif is animated only as a doc
        assertEquals(DeviceItem.Type.DOC, DevicePicker.getType("image/gif", asDocs = false))
        assertEquals(DeviceItem.Type.DOC, DevicePicker.getType("application/pdf", asDocs = false))
        assertEquals(DeviceItem.Type.DOC, DevicePicker.getType(null, asDocs = false))
    }

    @Test fun imagesThatAreNotPhotosAreAttachedAsDocs() {
        assertEquals(DeviceItem.Type.DOC, DevicePicker.getNotPhotoType(DeviceItem.Type.PHOTO))
        assertEquals(DeviceItem.Type.DOC, DevicePicker.getNotPhotoType(DeviceItem.Type.DOC))
        assertEquals(DeviceItem.Type.VIDEO, DevicePicker.getNotPhotoType(DeviceItem.Type.VIDEO))
    }

    @Test fun filesAreAttachedAsDocs() {
        assertEquals(DeviceItem.Type.DOC, DevicePicker.getType("image/jpeg", asDocs = true))
        assertEquals(DeviceItem.Type.DOC, DevicePicker.getType("video/mp4", asDocs = true))
    }

    @Test fun nameIsKept() {
        assertEquals("report 2024.pdf", DevicePicker.getSafeName("report 2024.pdf", "pdf"))
        assertEquals("\u043E\u0442\u0447\u0451\u0442.docx", DevicePicker.getSafeName("\u043E\u0442\u0447\u0451\u0442.docx", null))
    }

    @Test fun nameCantLeaveItsFolder() {
        assertEquals("passwd", DevicePicker.getSafeName("../../etc/passwd", null))
        assertEquals("a.txt", DevicePicker.getSafeName("..\\a.txt", null))
        assertEquals("file", DevicePicker.getSafeName("..", null))
        assertEquals("file.jpg", DevicePicker.getSafeName("/", "jpg"))
    }

    @Test fun nameGetsExtensionIfThereIsNoOne() {
        assertEquals("1000012345.jpg", DevicePicker.getSafeName("1000012345", "jpg"))
        assertEquals("file.mp4", DevicePicker.getSafeName(null, "mp4"))
        assertEquals("file", DevicePicker.getSafeName("", null))
    }

    @Test fun longNameIsCut() {
        val name = DevicePicker.getSafeName("a".repeat(300) + ".pdf", null)
        assertEquals(100, name.length)
        assertEquals("a.pdf", name.takeLast(5))
    }
}
