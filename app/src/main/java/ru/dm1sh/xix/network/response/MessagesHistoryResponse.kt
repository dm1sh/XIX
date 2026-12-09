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

package ru.dm1sh.xix.network.response

import com.google.gson.annotations.Expose
import com.google.gson.annotations.SerializedName
import ru.dm1sh.xix.model.Conversation
import ru.dm1sh.xix.model.Group
import ru.dm1sh.xix.model.User
import ru.dm1sh.xix.model.messages.Message
import ru.dm1sh.xix.utils.matchesChatId
import ru.dm1sh.xix.utils.matchesGroupId
import ru.dm1sh.xix.utils.matchesUserId

data class MessagesHistoryResponse(
        @SerializedName("count")
        @Expose
        val count: Int = 0,

        @SerializedName("items")
        @Expose
        val items: ArrayList<Message> = arrayListOf(),

        @SerializedName("profiles")
        @Expose
        val profiles: ArrayList<User>,

        @SerializedName("groups")
        @Expose
        val groups: ArrayList<Group>,

        @SerializedName("conversations")
        @Expose
        val conversations: ArrayList<Conversation>?
) {
    fun getProfileById(id: Int) = profiles.find { it.id == id }

    fun getGroupById(id: Int) = groups.find { it.id == id }

    fun getConversationById(id: Int) = conversations?.find { it.peer?.id == id }

    fun getNameForMessage(message: Message) = when {
        message.fromId.matchesUserId() -> getProfileById(message.fromId)?.fullName
        message.fromId.matchesGroupId() -> getGroupById(-message.fromId)?.name
        message.peerId.matchesChatId() -> getConversationById(message.peerId)?.chatSettings?.title
        else -> null
    }

    fun getPhotoForMessage(message: Message) = when {
        message.fromId.matchesUserId() -> getProfileById(message.fromId)?.photo100
        message.fromId.matchesGroupId() -> getGroupById(-message.fromId)?.photo100
        message.peerId.matchesChatId() -> getConversationById(message.peerId)?.chatSettings?.photo?.photo100
        else -> null
    }

    fun isMessageRead(message: Message) = message.isOut() && message.id <= getConversationById(message.peerId)?.outRead ?: 0
            || !message.isOut() && message.id <= getConversationById(message.peerId)?.inRead ?: 0
}