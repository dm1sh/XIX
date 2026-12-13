package ru.dm1sh.xix.network

import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.reflect.TypeToken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import ru.dm1sh.xix.network.response.BaseResponse
import ru.dm1sh.xix.network.response.GroupsResponse
import ru.dm1sh.xix.network.response.findDeleteError

class ApiResponsesTest {
    @Test fun decodesGroupsWrappedIntoObject() {
        val type = object : TypeToken<BaseResponse<GroupsResponse>>() {}.type
        val parsed: BaseResponse<GroupsResponse> = Gson().fromJson(
            """{"response":{"groups":[{"id":1,"name":"VK API","screen_name":"apiclub","is_closed":0,"photo_100":"avatar","members_count":7}],"profiles":[]}}""", type)
        val group = parsed.response!!.groups.single()
        assertEquals(1, group.id)
        assertEquals("VK API", group.name)
        assertEquals("avatar", group.photo100)
        assertEquals(-1, group.getPeerId())
    }

    @Test fun decodesNoGroupsWhenListIsOmitted() {
        val type = object : TypeToken<BaseResponse<GroupsResponse>>() {}.type
        val parsed: BaseResponse<GroupsResponse> = Gson().fromJson("""{"response":{"profiles":[]}}""", type)
        assertEquals(0, parsed.response!!.groups.size)
    }

    @Test fun deletedMessagesListHasNoError() {
        val response = parseDelete("""{"response":[{"peer_id":8,"message_id":42,"conversation_message_id":3,"response":1}]}""")
        assertNull(response.findDeleteError())
    }

    @Test fun deletedMessagesListReportsFailedMessage() {
        val response = parseDelete(
            """{"response":[{"message_id":42,"response":1},{"message_id":43,"response":0,"error":{"code":924,"description":"Can't delete this message for everybody"}}]}""")
        val error = response.findDeleteError()!!
        assertEquals(924, error.code)
        assertEquals("Can't delete this message for everybody", error.friendlyMessage())
    }

    @Test fun deletedMessagesMapIsStillAccepted() {
        assertNull(parseDelete("""{"response":{"42":1,"43":1}}""").findDeleteError())
    }

    @Test fun malformedDeleteErrorDoesNotThrow() {
        val error = parseDelete("""{"response":[1,{"error":"oops"},{"error":{"code":"x"}}]}""").findDeleteError()!!
        assertEquals(0, error.code)
        assertNull(error.message)
    }

    private fun parseDelete(json: String): JsonElement {
        val type = object : TypeToken<BaseResponse<JsonElement>>() {}.type
        return Gson().fromJson<BaseResponse<JsonElement>>(json, type).response!!
    }
}
