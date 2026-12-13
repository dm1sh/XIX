package ru.dm1sh.xix.utils

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.dm1sh.xix.network.response.ChatPreviewResponse
import ru.dm1sh.xix.network.response.JoinChatResponse

class ChatInvitesTest {

    @Test fun inviteLinksAreRecognized() {
        assertTrue(isChatInvite("https://vk.me/join/AJQ1d7mKlA=="))
        assertTrue(isChatInvite("http://vk.me/join/AJQ1d_7m/KlA5x8Wq3Zc="))
        assertTrue(isChatInvite("vk.me/join/AJQ1d7mKlA=="))
        assertTrue(isChatInvite(" https://VK.me/join/AJQ1d7mKlA== "))
        assertTrue(isChatInvite("https://vk.com/join/AJQ1d7mKlA=="))
    }

    @Test fun otherLinksAreNotInvites() {
        assertFalse(isChatInvite(null))
        assertFalse(isChatInvite(""))
        assertFalse(isChatInvite("https://vk.me/join/"))
        assertFalse(isChatInvite("https://vk.me/durov"))
        assertFalse(isChatInvite("https://vk.com/id1"))
        assertFalse(isChatInvite("https://notvk.me/join/AJQ1d7mKlA=="))
        assertFalse(isChatInvite("https://example.com/?u=https://vk.me/join/AJQ1d7mKlA=="))
        assertFalse(isChatInvite("https://vk.me.example.com/join/AJQ1d7mKlA=="))
    }

    @Test fun chatIdIsConvertedToPeerId() {
        assertEquals(2000000153, chatIdToPeerId(153))
    }

    @Test fun decodesPreviewOfJoinedChat() {
        val preview = Gson().fromJson(
                """{"preview":{"admin_id":1,"joined":true,"local_id":153,"members":[1,2],"members_count":2,"title":"chat","photo":{"photo_50":"a","photo_100":"b","photo_200":"c"}},"profiles":[]}""",
                ChatPreviewResponse::class.java).preview!!
        assertTrue(preview.isJoined)
        assertEquals(153, preview.localId)
        assertEquals("chat", preview.title)
        assertEquals("b", preview.photo?.photo100)
    }

    @Test fun decodesPreviewOfNewChat() {
        val preview = Gson().fromJson(
                """{"preview":{"admin_id":1,"members":[1,2],"title":"chat"}}""",
                ChatPreviewResponse::class.java).preview!!
        assertFalse(preview.isJoined)
        assertEquals(0, preview.localId)
        assertEquals(null, preview.photo)

        val numeric = Gson().fromJson("""{"preview":{"joined":1,"local_id":7}}""", ChatPreviewResponse::class.java).preview!!
        assertTrue(numeric.isJoined)
    }

    @Test fun decodesJoinedChat() {
        assertEquals(153, Gson().fromJson("""{"chat_id":153}""", JoinChatResponse::class.java).chatId)
    }
}
