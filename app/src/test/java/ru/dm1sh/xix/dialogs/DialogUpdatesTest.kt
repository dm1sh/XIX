package ru.dm1sh.xix.dialogs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.dm1sh.xix.background.longpoll.models.events.OwnMessageEvent
import ru.dm1sh.xix.data.dialogs.Dialog
import ru.dm1sh.xix.dialogs.viewmodels.showEditedMessage
import ru.dm1sh.xix.dialogs.viewmodels.showOwnMessage

class DialogUpdatesTest {

    @Test fun sentMessageBecomesTheLastOne() {
        val dialog = dialog()
        assertTrue(dialog.showOwnMessage(OwnMessageEvent(11, PEER_ID, 200, "sent", isEdited = false)))
        assertEquals(11, dialog.messageId)
        assertEquals("sent", dialog.text)
        assertEquals(200, dialog.timeStamp)
        assertTrue(dialog.isOut)
        assertFalse(dialog.isRead)
        assertEquals(2, dialog.unreadCount)
    }

    @Test fun editedLastMessageChangesTextOnly() {
        val dialog = dialog()
        assertTrue(dialog.showOwnMessage(OwnMessageEvent(10, PEER_ID, 200, "edited", isEdited = true)))
        assertEquals("edited", dialog.text)
        assertEquals(100, dialog.timeStamp)
        assertFalse(dialog.isOut)
        assertTrue(dialog.isRead)

        assertTrue(dialog.showEditedMessage(10, "edited again"))
        assertEquals("edited again", dialog.text)
    }

    @Test fun olderMessagesAreIgnored() {
        val dialog = dialog()
        assertFalse(dialog.showOwnMessage(OwnMessageEvent(9, PEER_ID, 200, "old", isEdited = true)))
        assertFalse(dialog.showEditedMessage(9, "old"))
        assertFalse(dialog.showEditedMessage(11, "unknown"))
        assertEquals(dialog(), dialog)
    }

    private fun dialog() = Dialog(
            peerId = PEER_ID,
            messageId = 10,
            title = "title",
            photo = null,
            text = "text",
            timeStamp = 100,
            isOut = false,
            isRead = true,
            unreadCount = 2,
            isOnline = false,
            isMute = false,
            isPinned = false,
            alias = null
    )

    private companion object {
        const val PEER_ID = 8
    }
}
