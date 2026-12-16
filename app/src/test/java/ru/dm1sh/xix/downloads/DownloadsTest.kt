package ru.dm1sh.xix.downloads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DownloadsTest {

    @Test fun keyOfDocHasNoParams() {
        assertEquals("/doc1_2", Downloads.getKey("https://vk.com/doc1_2?hash=abc&dl=def&api=1&no_preview=1"))
        assertEquals(
                Downloads.getKey("https://vk.com/doc1_2?hash=abc&dl=def"),
                Downloads.getKey("https://vk.com/doc1_2?hash=abc&dl=other#top")
        )
    }

    @Test fun keyDoesNotDependOnServer() {
        assertEquals(
                Downloads.getKey("https://sun9-1.userapi.com/s/v1/ig2/photo.jpg?quality=95"),
                Downloads.getKey("https://sun9-80.userapi.com/s/v1/ig2/photo.jpg?quality=96")
        )
    }

    @Test fun keysOfDifferentFilesDiffer() {
        assertNotEquals(Downloads.getKey("https://vk.com/doc1_2?hash=abc"), Downloads.getKey("https://vk.com/doc1_3?hash=abc"))
    }

    @Test fun keyOfAddressWithoutPathIsTheAddress() {
        assertEquals("https://vk.com", Downloads.getKey("https://vk.com"))
        assertEquals("https://vk.com?doc=1", Downloads.getKey("https://vk.com?doc=1"))
    }

    @Test fun progressIsKeptUntilTheDownloadIsOver() {
        val changed = arrayListOf<String>()
        val listener: (String) -> Unit = { changed.add(it) }
        Downloads.addProgressListener(listener)

        assertNull(Downloads.getProgress("/doc1_2"))
        Downloads.setProgress("/doc1_2", Downloads.PROGRESS_UNKNOWN)
        assertEquals(Downloads.PROGRESS_UNKNOWN, Downloads.getProgress("/doc1_2"))
        Downloads.setProgress("/doc1_2", 40)
        assertEquals(40, Downloads.getProgress("/doc1_2"))
        assertNull(Downloads.getProgress("/doc1_3"))
        Downloads.setProgress("/doc1_2", null)
        assertNull(Downloads.getProgress("/doc1_2"))

        Downloads.removeProgressListener(listener)
        Downloads.setProgress("/doc1_2", 50)
        Downloads.setProgress("/doc1_2", null)
        assertEquals(listOf("/doc1_2", "/doc1_2", "/doc1_2"), changed)
    }
}
