package ru.dm1sh.xix.chats.messages.chat.base

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReplyNavigationTest {
    @Test fun acceptsCurrentOrUnspecifiedPeer() {
        assertEquals(123L, replyTargetId(-456, 123, -456))
        assertEquals(123L, replyTargetId(-456, 123, 0))
    }

    @Test fun rejectsMissingIdAndOtherConversations() {
        assertNull(replyTargetId(123, 0, 123))
        assertNull(replyTargetId(123, -1, 123))
        assertNull(replyTargetId(123, 456, 789))
    }
}
