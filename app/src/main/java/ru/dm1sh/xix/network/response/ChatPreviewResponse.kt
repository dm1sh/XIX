package ru.dm1sh.xix.network.response

import com.google.gson.JsonPrimitive
import com.google.gson.annotations.SerializedName
import ru.dm1sh.xix.model.ChatPhoto

data class ChatPreviewResponse(
        @SerializedName("preview")
        val preview: ChatPreview? = null
)

data class ChatPreview(
        @SerializedName("title")
        val title: String? = null,

        /**
         * id of the chat for the current user
         */
        @SerializedName("local_id")
        val localId: Int = 0,

        @SerializedName("joined")
        val joined: JsonPrimitive? = null,

        @SerializedName("photo")
        val photo: ChatPhoto? = null
) {

    /**
     * if the current user is already in the chat
     */
    val isJoined: Boolean
        get() = when {
            joined == null -> false
            joined.isBoolean -> joined.asBoolean
            joined.isNumber -> joined.asInt == 1
            else -> false
        }
}

data class JoinChatResponse(
        @SerializedName("chat_id")
        val chatId: Int = 0
)
