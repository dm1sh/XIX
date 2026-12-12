package ru.dm1sh.xix.search

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.dm1sh.xix.network.response.BaseResponse
import ru.dm1sh.xix.network.response.ListResponse

class SearchModelsTest {
    @Test fun decodesLargeUserIdsWithoutOverflow() {
        val type = object : TypeToken<BaseResponse<ListResponse<SearchUser>>>() {}.type
        val parsed: BaseResponse<ListResponse<SearchUser>> = Gson().fromJson(
            """{"response":{"items":[{"id":200000550652,"first_name":"test"}],"count":1}}""", type)
        assertEquals(200000550652L, parsed.response!!.items[0].toResult().peerId)
    }

    @Test fun decodesLargeMessageIdsWithoutOverflow() {
        val item = Gson().fromJson("""{"id":200000550652,"peer_id":200000550652,"text":"hello"}""", MessageSearchItem::class.java)
        assertEquals(200000550652L, item.id)
        assertTrue(item.peerId > Int.MAX_VALUE)
    }
    @Test fun searchUsesExplicitPeerTypeRatherThanNumericThreshold() {
        val response = Gson().fromJson(
            """{"items":[{"peer":{"id":200000550652,"type":"user"}}],"profiles":[{"id":200000550652,"first_name":"Large"}]}""",
            SearchConversations::class.java)
        assertEquals("Large", response.toResults().single().title)
        assertEquals(200000550652L, response.toResults().single().peerId)
    }

    @Test fun messageSearchUsesSenderAndConversationMetadata() {
        val response = Gson().fromJson(
            """{"count":1,"items":[{"id":42,"peer_id":2000000007,"from_id":8,"text":"hello"}],"profiles":[{"id":8,"first_name":"Ada","photo_100":"avatar"}],"conversations":[{"peer":{"id":2000000007,"type":"chat"},"chat_settings":{"title":"Group"}}]}""",
            MessageSearchResponse::class.java)
        val row = response.toRows().single()
        assertEquals("Ada", row.title)
        assertEquals("avatar", row.photo)
        assertEquals("Group", row.conversationTitle)
        assertEquals("Group · hello", row.body)
    }

}
