package ru.dm1sh.xix.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import ru.dm1sh.xix.model.User
import ru.dm1sh.xix.model.attachments.Attachment
import ru.dm1sh.xix.model.attachments.Video
import ru.dm1sh.xix.model.attachments.VideoThumb
import ru.dm1sh.xix.model.messages.Message
import ru.dm1sh.xix.model.messages.Reaction
import java.io.File

class ListsCacheTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val key = ByteArray(32) { it.toByte() }

    private fun cache(version: Int = 1, key: ByteArray = this.key) =
            ListsCache(folder.root, version) { key }

    private fun files() = folder.root.walkTopDown().filter(File::isFile).toList()

    @Test fun returnsNullWhenNothingIsStored() {
        assertNull(cache().read(1, ListsCache.FRIENDS, User::class.java))
    }

    @Test fun restoresFriends() {
        val friends = listOf(
                User(id = 1, firstName = "Ivan", lastName = "Petrov", photo100 = "https://example.com/1.jpg"),
                User(id = 2, firstName = "Anna", lastName = "Ivanova")
        )
        cache().write(7, ListsCache.FRIENDS, friends)

        assertEquals(friends, cache().read(7, ListsCache.FRIENDS, User::class.java))
    }

    @Test fun restoresMessages() {
        val video = Video(id = 5, ownerId = 6, title = "video", thumbs = listOf(
                VideoThumb("https://example.com/big.jpg", 320, 240),
                VideoThumb("https://example.com/small.jpg", 130, 98)
        ))
        val reply = Message(id = 9, peerId = 2000000001, fromId = 3, text = "reply", conversationMessageId = 4)
        val messages = listOf(
                Message(
                        id = 11, peerId = 2000000001, date = 1700000000, fromId = 2, text = "hello",
                        attachments = arrayListOf(Attachment(type = Attachment.TYPE_VIDEO, video = video)),
                        fwdMessages = arrayListOf(Message(id = 8, fromId = 4, text = "forwarded")),
                        replyMessage = reply,
                        conversationMessageId = 5,
                        reactionId = 2,
                        reactions = arrayListOf(Reaction(reactionId = 2, count = 3, userIds = listOf(1, 2, 3))),
                        read = true, name = "Anna Ivanova", photo = "https://example.com/2.jpg"
                ),
                Message(id = 10, peerId = 2000000001, out = 1, text = "hi")
        )
        val name = ListsCache.messages(2000000001)
        cache().write(7, name, messages)

        val restored = cache().read(7, name, Message::class.java)
        assertEquals(messages, restored)
        // lazy properties must survive
        assertEquals("https://example.com/big.jpg", restored!![0].attachments!![0].video!!.maxPhoto)
    }

    @Test fun storesNothingReadable() {
        cache().write(7, ListsCache.FRIENDS, listOf(User(id = 1, firstName = "Sensitive")))

        val stored = files().single().readBytes().toString(Charsets.ISO_8859_1)
        assertFalse(stored.contains("Sensitive"))
    }

    @Test fun keepsAccountsApart() {
        cache().write(7, ListsCache.FRIENDS, listOf(User(id = 1)))

        assertNull(cache().read(8, ListsCache.FRIENDS, User::class.java))
        assertNull(cache().read(0, ListsCache.FRIENDS, User::class.java))
    }

    @Test fun storesNothingWithoutAccount() {
        cache().write(0, ListsCache.FRIENDS, listOf(User(id = 1)))

        assertTrue(files().isEmpty())
    }

    @Test fun overwrites() {
        cache().write(7, ListsCache.FRIENDS, listOf(User(id = 1), User(id = 2)))
        cache().write(7, ListsCache.FRIENDS, listOf(User(id = 3)))

        assertEquals(listOf(User(id = 3)), cache().read(7, ListsCache.FRIENDS, User::class.java))
        assertEquals(1, files().size)
    }

    @Test fun ignoresDataOfAnotherKey() {
        cache().write(7, ListsCache.FRIENDS, listOf(User(id = 1)))

        val anotherKey = ByteArray(32) { (it + 1).toByte() }
        assertNull(cache(key = anotherKey).read(7, ListsCache.FRIENDS, User::class.java))
    }

    @Test fun ignoresBrokenFile() {
        cache().write(7, ListsCache.FRIENDS, listOf(User(id = 1)))
        files().single().writeText("broken")

        assertNull(cache().read(7, ListsCache.FRIENDS, User::class.java))
    }

    @Test fun dropsDataOfAnotherVersion() {
        cache(version = 1).write(7, ListsCache.FRIENDS, listOf(User(id = 1)))

        assertNull(cache(version = 2).read(7, ListsCache.FRIENDS, User::class.java))
        cache(version = 2).write(7, ListsCache.FRIENDS, listOf(User(id = 2)))
        assertEquals(1, files().size)
        assertEquals(listOf(User(id = 2)), cache(version = 2).read(7, ListsCache.FRIENDS, User::class.java))
    }

    @Test fun clearsOneAccount() {
        cache().write(7, ListsCache.FRIENDS, listOf(User(id = 1)))
        cache().write(8, ListsCache.FRIENDS, listOf(User(id = 2)))
        cache().clear(7)

        assertNull(cache().read(7, ListsCache.FRIENDS, User::class.java))
        assertEquals(listOf(User(id = 2)), cache().read(8, ListsCache.FRIENDS, User::class.java))
    }

    @Test fun clearsEverything() {
        cache().write(7, ListsCache.FRIENDS, listOf(User(id = 1)))
        cache().write(8, ListsCache.messages(1), listOf(Message(id = 1)))
        cache().clear()

        assertTrue(files().isEmpty())
    }

    @Test fun keepsOnlyRecentFiles() {
        val cache = cache()
        repeat(130) { cache.write(7, ListsCache.messages(it), listOf(Message(id = it))) }

        assertTrue(files().size <= 120)
        assertEquals(listOf(Message(id = 129)), cache.read(7, ListsCache.messages(129), Message::class.java))
    }
}
