/*
 * xvii - messenger for vk
 * Copyright (C) 2021  TwoEightNine
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package ru.dm1sh.xix.model

import android.content.Context
import com.google.gson.annotations.Expose
import com.google.gson.annotations.SerializedName
import ru.dm1sh.xix.R
import ru.dm1sh.xix.chatowner.model.ChatOwner
import ru.dm1sh.xix.model.attachments.Photo
import ru.dm1sh.xix.model.attachments.PhotoSize
import ru.dm1sh.xix.model.messages.Message
import ru.dm1sh.xix.utils.shortifyNumber

data class Conversation(

        @SerializedName("chat_settings")
        @Expose
        val chatSettings: ChatSettings? = null,

        @SerializedName("unread_count")
        @Expose
        val unreadCount: Int = 0,

        @SerializedName("in_read")
        @Expose
        val inRead: Int = 0,

        @SerializedName("out_read")
        @Expose
        val outRead: Int = 0,

        @SerializedName("peer")
        @Expose
        val peer: Peer? = null,

        @SerializedName("can_write")
        @Expose
        val canWrite: CanWrite? = null
) : ChatOwner {

    override fun getPeerId() = peer?.id ?: 0

    override fun getAvatar() = chatSettings?.photo?.photo100

    override fun getTitle() = chatSettings?.title ?: ""

    override fun getInfoText(context: Context): String {
        val count = chatSettings?.membersCount ?: 0
        val number = shortifyNumber(count)
        return context.resources.getQuantityString(R.plurals.participants, count, number)
    }

    override fun getPrivacyInfo(context: Context): String? = when {
        canWrite?.allowed == false -> context.getString(R.string.unable_to_write)
        else -> null
    }

    fun isRead() = inRead == outRead

    companion object {
        const val FIELDS = ""
    }
}

data class ChatSettings(

        @SerializedName("title")
        @Expose
        val title: String? = "",

        @SerializedName("photo")
        @Expose
        val photo: ChatPhoto,

        @SerializedName("members_count")
        val membersCount: Int = 0,

        @SerializedName("active_ids")
        val activeIds: List<Int> = arrayListOf(),

        @SerializedName("pinned_message")
        val pinnedMessage: Message? = null
)

data class ChatPhoto(

        @SerializedName("photo_100")
        @Expose
        val photo100: String = "",

        @SerializedName("photo_200")
        val photo200: String? = null
) {

    /**
     * the biggest picture of the chat as a viewable photo, null if the chat has no own picture
     */
    fun asPhoto(): Photo? {
        val hasLarge = !photo200.isNullOrBlank()
        val url = (if (hasLarge) photo200 else photo100) ?: return null
        if (url.isBlank() || STUB_MARKER in url) return null

        val size = if (hasLarge) 200 else 100
        return Photo(sizes = arrayListOf(PhotoSize(Photo.TYPE_X, url, size, size)), width = size, height = size)
    }

    companion object {
        private const val STUB_MARKER = "/images/camera_"
    }
}

data class CanWrite(

        @SerializedName("allowed")
        @Expose
        val allowed: Boolean = true,

        @SerializedName("reason")
        @Expose
        val reason: Int = 0
)

data class Peer(
        @SerializedName("id")
        @Expose
        val id: Int
)